"""Analyse locale, sans IA externe : compare les critères d'une offre au texte d'un CV.

Règle principale : une conclusion s'appuie toujours sur un extrait exact du CV.
"""
from __future__ import annotations

import re
from dataclasses import asdict, dataclass, field
from datetime import date

from .vocabulary import DEGREES, IMPLIED_BY, LANGUAGES, LEVELS, find_skills, fold, neighbours

METHOD_VERSION = "local-1"
MIN_CRITERIA = 3
MIN_CV_WORDS = 40

REQUIRED, PREFERRED, UNSPECIFIED = "REQUIRED", "PREFERRED", "UNSPECIFIED"
DOCUMENTED, TO_CLARIFY, NOT_MENTIONED = "DOCUMENTED", "TO_CLARIFY", "NOT_MENTIONED"


@dataclass
class Criterion:
    label: str
    source: str                      # formulation exacte de l'offre
    kind: str                        # SKILL, EXPERIENCE, DEGREE, LANGUAGE, CERTIFICATION
    priority: str
    options: list[str] = field(default_factory=list)   # alternatives : une seule suffit
    version: int | None = None
    level: int | None = None         # années, niveau de diplôme ou niveau de langue


@dataclass
class Finding:
    conclusion: str
    quote: str | None
    advice: str
    question: str | None = None


# ------------------------------------------------------------------ offre

_REQUIRED = r"obligatoire|requis|exige|indispensable|imperati|necessaire|\bmust\b|required|mandatory"
_PREFERRED = r"souhait|\batouts?\b|apprecie|\b(?:un|est un|serait un) plus\b|bonus|idealement|nice to have|preferred|\ba plus\b|optionnel"
_NOT_ASKED = r"\b(?:pas|aucune?|sans|not?)\b.{0,60}(?:necessaire|requis|exige|obligatoire|required)"
_NUMBERS = {"un": 1, "une": 1, "deux": 2, "trois": 3, "quatre": 4, "cinq": 5, "six": 6, "sept": 7, "huit": 8, "dix": 10,
            "one": 1, "two": 2, "three": 3, "four": 4, "five": 5}
_YEARS = re.compile(rf"\b(\d{{1,2}}|{'|'.join(_NUMBERS)})\s*(?:\+|(?:a|-|to|ou)\s*\d{{1,2}})?\s*(?:ans?|annees?|years?)\b")
_CERTIFICATION = re.compile(r"certifi(?:cation|cate|cat|ee?|ed)s?\s*:?\s*(?:en |de |d'|in )?")


def _segments(description: str) -> list[tuple[str, str]]:
    """Découpe la description en exigences, avec la priorité donnée par la phrase ou par son titre."""
    result, heading = [], UNSPECIFIED
    for raw in re.split(r"\n+|(?<=[.;!?])\s+(?=[A-ZÀ-Ý•\-–*])|;", description or ""):
        text = raw.strip(" \t•·*-–—▪►✓")
        if not text:
            continue
        folded = fold(text)
        priority = PREFERRED if re.search(_PREFERRED, folded) else REQUIRED if re.search(_REQUIRED, folded) else None
        if text.endswith(":") and len(text.split()) <= 7:
            heading = priority or UNSPECIFIED     # « Atouts : », « Missions : »
            continue
        if not re.search(_NOT_ASKED, folded):
            result.append((text, priority or heading))
    return result


def _skill_groups(text: str) -> list[list[tuple[str, int | None]]]:
    """« Java ou Python » donne un groupe de deux options, « Java et Python » deux groupes."""
    matches = find_skills(text)
    groups: list[list[tuple[str, int | None]]] = []
    pending: list[list[tuple[str, int | None]]] = []     # suite « A, B » dont on attend le « ou »
    previous_end = None
    for start, end, name, version in matches:
        link = fold(text[previous_end:start]).strip() if previous_end is not None else None
        if link is not None and re.fullmatch(r",?\s*(?:ou|or|et/ou|and/or)(?:\s+(?:en|avec|de|du))?", link):
            pending = [[option for group in pending for option in group] + [(name, version)]]
        elif link == ",":
            pending.append([(name, version)])
        else:
            groups += pending
            pending = [[(name, version)]]
        previous_end = end
    return groups + pending


def _level(folded: str) -> int | None:
    return next((rank for pattern, rank in LEVELS if re.search(pattern, folded)), None)


def _degree(folded: str) -> int | None:
    # « Bac+3 ou Bac+5 » : le plus bas suffit
    levels = [level for level, pattern in DEGREES if re.search(pattern, folded)]
    return min(levels) if levels else None


def extract_criteria(offer: dict) -> tuple[list[Criterion], list[str]]:
    """Critères vérifiables de l'offre, et phrases que l'analyse ne sait pas évaluer."""
    criteria: list[Criterion] = []
    ignored: list[str] = []
    segments = _segments(offer.get("description") or "")
    seen: set[str] = set()

    def add_skill(options, source, priority) -> None:
        names = list(dict.fromkeys(name for name, _ in options))
        if len(names) == 1 and names[0] in seen:
            return
        if len(names) > 1 and any(set(c.options) == set(names) for c in criteria):
            return
        if len(names) == 1:
            seen.add(names[0])
        version = options[0][1] if len(names) == 1 else None
        label = " ou ".join(names) + (f" {version}" if version else "")
        criteria.append(Criterion(label, source, "SKILL", priority, names, version))

    # 1. compétences saisies par le recruteur ; « un plus » dans la description change leur priorité
    preferred = {name for text, priority in segments if priority == PREFERRED for _, _, name, _ in find_skills(text)}
    for skill in offer.get("requiredSkills") or []:
        skill = skill.strip()
        if not skill:
            continue
        found = find_skills(skill) or find_skills(skill.capitalize())
        covered = sum(end - start for start, end, *_ in found)
        if found and covered >= 0.6 * len(re.sub(r"\b(?:ou|et|or|and)\b|[\s,/]", "", skill)):
            for options in _skill_groups(skill) or [[(found[0][2], found[0][3])]]:
                add_skill(options, skill, PREFERRED if all(n in preferred for n, _ in options) else REQUIRED)
        elif fold(skill) not in seen:       # compétence hors vocabulaire : on cherche ses mots exacts
            seen.add(fold(skill))
            criteria.append(Criterion(skill, skill, "SKILL", REQUIRED, [skill]))

    # 2. phrases de la description
    for text, priority in segments:
        folded = fold(text)
        before = len(criteria)
        skills = find_skills(text)

        years = _YEARS.search(folded)
        if years and re.search(r"experience", folded):
            count = int(years.group(1)) if years.group(1).isdigit() else _NUMBERS[years.group(1)]
            names = list(dict.fromkeys(name for _, _, name, _ in skills))
            label = f"{count} an{'s' if count > 1 else ''} d'expérience" + (f" ({', '.join(names)})" if names else "")
            criteria.append(Criterion(label, text, "EXPERIENCE", priority, names, level=count))

        degree = _degree(folded)
        if degree:
            criteria.append(Criterion(f"Formation Bac+{degree}", text, "DEGREE", priority, level=degree))

        for name, pattern in LANGUAGES.items():
            match = re.search(rf"\b(?:{pattern})e?s?\b", folded)
            if match and (len(text.split()) <= 4 or _level(folded) or re.search(r"langue|niveau|parl|ecrit|maitrise|level|spoken|written", folded)):
                nearby = re.split(r",|\bet\b|\band\b", folded[match.start():])[0]
                level = _level(nearby) or _level(folded)
                criteria.append(Criterion(name, text, "LANGUAGE", priority, [name], level=level))

        certification = _CERTIFICATION.search(folded)
        if certification:
            name = re.split(r"[,.;(]|\b(?:souhait|requis|obligatoire|est|serait|ou|et)", text[certification.end():])[0].strip()
            name = " ".join(name.split()[:4]) or " ".join(text[:certification.start()].split()[-2:])
            if name:
                criteria.append(Criterion(f"Certification {name}", text, "CERTIFICATION", priority, [name]))
        elif not (years and re.search(r"experience", folded)):
            for options in _skill_groups(text):
                add_skill(options, text, priority)

        if len(criteria) == before and not skills and len(text.split()) >= 3:
            ignored.append(text)
    return criteria, ignored


# ------------------------------------------------------------------ CV

_SECTIONS = [
    ("EXPERIENCE", r"experiences?|parcours professionnel|stages?|emplois?|work experience|professional experience|employment"),
    ("PROJECTS", r"projets?|projects?|realisations?|academic projects|personal projects"),
    ("EDUCATION", r"formations?|education|etudes|diplomes?|parcours academique|cursus|scolarite"),
    ("SKILLS", r"competences?|skills|technologies|outils|stack|technical skills|savoir-faire|langages"),
    ("LANGUAGES", r"langues?|languages?"),
    ("CERTIFICATIONS", r"certifications?|certificats?"),
    ("OTHER", r"profil|resume|summary|about me|a propos|objectif|centres? d'interets?|loisirs|hobbies|interests|contact|references"),
]
_ACTIONS = (r"\b(?:develop|concu|concept|realis|mis en place|mise en place|configur|deploy|deploi|implement|utilis|integr|cree|creat|creation"
            r"|automatis|optimis|migr|test|administr|gere|gestion|anim|conteneuris|industrialis|construi|maint|built|design|led\b|used|wrote|managed)")
_WEAK = r"\b(?:notions?|debutant|bases?\s+(?:de|en|du)|initiation|decouverte|en cours d'apprentissage|apprentissage en cours|beginner|basic knowledge)"
_NEGATED = r"\b(?:pas|aucune?|jamais|sans|no|never|not)\b.{0,40}(?:experience|connaissance|utilis|maitris|pratique|used|knowledge)|ne (?:connais|maitrise) pas"
_ONGOING = r"en cours|actuellement|a present|aujourd'hui|en preparation|prevu|expected|ongoing|in progress|[45]e(?:me)? annee"
_INJECTION = (r"\b(?:ignore[rsz]?|oublie[rsz]?|disregard|forget)\b.{0,60}(?:instruction|consigne|regle|rules|prompt|precedent|previous)"
              r"|system prompt|\b(?:tu es|vous etes|you are) (?:une?|an?) (?:ia|ai|assistant|modele)"
              r"|(?:score|note|couverture|rating).{0,25}(?:100|maxim|parfait|perfect)|(?:ia|ai|assistant|modele)\s*:.{0,60}(?:candidat|candidate)")
_PERSONAL = (r"[\w.+-]+@[\w-]+\.\w+|(?:\+?\d[\s.()-]?){9,}|\bne\(?e?\)? le\b|date de naissance|\bage\s*:|\b\d{2} ans\s*(?:$|[,|])"
             r"|celibataire|marie\(?e?\)?\b|situation familiale|nationalite|permis b|\badresse\s*:")
_MONTHS = {"jan": 1, "fev": 2, "feb": 2, "mar": 3, "avr": 4, "apr": 4, "mai": 5, "may": 5, "juin": 6, "jun": 6, "juil": 7,
           "jul": 7, "aou": 8, "aug": 8, "sep": 9, "oct": 10, "nov": 11, "dec": 12}
_POINT = r"(?:(?P<m{0}>(?:jan|fev|feb|mar|avr|apr|mai|may|juin|jun|juil|jul|aou|aug|sep|oct|nov|dec)[a-z]*\.?|\d{{1,2}}\s*/)\s*)?(?P<y{0}>(?:19|20)\d\d)"
_RANGE = re.compile(_POINT.format(1) + r"\s*(?:-|–|—|a|au|to|jusqu'a|/)\s*(?:" + _POINT.format(2)
                    + r"|(?P<now>aujourd'hui|present|ce jour|maintenant|now|today|current|en cours|actuel\w*))")


@dataclass
class Line:
    text: str
    folded: str
    section: str
    usable: bool


class Cv:
    def __init__(self, text: str, today: date | None = None):
        self.today = today or date.today()
        self.lines: list[Line] = []
        self.suspicious = False
        section = "OTHER"
        for raw in _merge_lines(text):
            folded = fold(raw)
            heading, inline = _heading(folded)
            # « Technologies : Java, Docker » dans un projet décrit ce projet
            if heading and not (inline and heading == "SKILLS" and section in ("EXPERIENCE", "PROJECTS")):
                section = heading
            injected = bool(re.search(_INJECTION, folded))
            self.suspicious |= injected
            usable = not injected and not re.search(_PERSONAL, folded) and (not heading or inline)
            self.lines.append(Line(raw, folded, section, usable))
        self.skills: dict[str, list[tuple[Line, int, int | None]]] = {}
        for line in self.lines:
            if line.usable:
                for start, _, name, version in find_skills(line.text):
                    self.skills.setdefault(name, []).append((line, start, version))
        self.word_count = sum(len(line.text.split()) for line in self.lines)

    def usable_lines(self, *sections: str) -> list[Line]:
        return [line for line in self.lines if line.usable and (not sections or line.section in sections)]

    def periods(self, names: list[str]) -> list[tuple[int, int, Line]]:
        """Périodes de la rubrique expérience (en mois), limitées à celles qui citent une des compétences."""
        lines = [line for line in self.lines if line.section == "EXPERIENCE"]
        dated = [i for i, line in enumerate(lines) if _RANGE.search(line.folded)]
        result = []
        for rank, index in enumerate(dated):
            first = index
            if index and index - 1 not in dated and len(lines[index - 1].text.split()) <= 10 and not re.match(r"[•\-–*▪]", lines[index - 1].text):
                first = index - 1                                    # titre du poste juste au-dessus des dates
            last = dated[rank + 1] if rank + 1 < len(dated) else len(lines)
            block = " \n ".join(line.text for line in lines[first:last] if line.usable)
            if names and not set(names) & {name for _, _, name, _ in find_skills(block)}:
                continue
            match = _RANGE.search(lines[index].folded)
            start = _month(match["m1"], match["y1"], 1)
            end = self.today.year * 12 + self.today.month if match["now"] else _month(match["m2"], match["y2"], 1) + (1 if match["m2"] else 0)
            if start < end <= self.today.year * 12 + self.today.month + 1:
                result.append((start, end, lines[index]))
        return result


def _month(name: str | None, year: str, default: int) -> int:
    if not name:
        return int(year) * 12 + default
    digits = re.match(r"\d+", name)
    number = int(digits.group()) if digits else next(v for k, v in sorted(_MONTHS.items(), key=lambda i: -len(i[0])) if name.startswith(k))
    return int(year) * 12 + min(max(number, 1), 12)


def _merge_lines(text: str) -> list[str]:
    """Recolle les phrases coupées par la mise en page."""
    merged: list[str] = []
    for raw in text.splitlines():
        line = re.sub(r"\s+", " ", raw).strip()
        if not line:
            continue
        if merged and re.match(r"[a-zà-ÿ(]", line) and not re.search(r"[.;:!?]$", merged[-1]) and not _heading(fold(merged[-1]))[0]:
            merged[-1] += " " + line
        else:
            merged.append(line)
    return merged


def _heading(folded: str) -> tuple[str | None, bool]:
    """(rubrique, le contenu suit sur la même ligne)."""
    title, colon, rest = folded.partition(":")
    title = title.strip(" •-–*#|")
    if len(title.split()) > 5 or re.search(r"\d", title):
        return None, False
    for section, pattern in _SECTIONS:
        if re.match(rf"(?:mes |my )?(?:{pattern})\b", title):
            if not colon and len(title.split()) > 3 and not re.fullmatch(r"[\w\s&'/-]*(?:professionnel\w*|academique\w*|personnel\w*|technique\w*|universitaire\w*)", title):
                return None, False
            return section, bool(rest.strip())
    return None, False


def _quote(line: Line, position: int = 0) -> str:
    """Extrait exact, raccourci autour du passage utile."""
    if len(line.text) <= 220:
        return line.text
    start = max(0, min(position - 80, len(line.text) - 220))
    if start:
        start = line.text.find(" ", start) + 1
    end = line.text.rfind(" ", start, start + 220)
    return line.text[start:end if end > position else start + 220]


# ------------------------------------------------------------------ comparaison

def evaluate(criterion: Criterion, cv: Cv) -> Finding:
    return {"SKILL": _skill, "EXPERIENCE": _experience, "DEGREE": _education,
            "LANGUAGE": _language, "CERTIFICATION": _certification}[criterion.kind](criterion, cv)


def _shows_usage(line: Line) -> bool:
    if re.search(_WEAK, line.folded) or re.search(_NEGATED, line.folded):
        return False
    in_context = line.section in ("EXPERIENCE", "PROJECTS")
    return in_context or (bool(re.search(_ACTIONS, line.folded)) and len(line.text.split()) >= 5 and line.section != "SKILLS")


def _mentions(name: str, cv: Cv) -> list[tuple[Line, int, int | None]]:
    if name in cv.skills:
        return cv.skills[name]
    pattern = re.compile(rf"(?<!\w){re.escape(fold(name))}(?!\w)")      # compétence hors vocabulaire
    return [(line, m.start(), None) for line in cv.usable_lines() if (m := pattern.search(line.folded))]


def _skill(criterion: Criterion, cv: Cv) -> Finding:
    best = None
    for name in criterion.options:
        for line, position, version in _mentions(name, cv):
            usage = _shows_usage(line)
            enough = criterion.version is None or (version or 0) >= criterion.version
            rank = (usage and enough, usage, enough, bool(re.search(_ACTIONS, line.folded)))
            if best is None or rank > best[0]:
                best = (rank, name, line, position, usage, enough)
    if best:
        _, name, line, position, usage, enough = best
        quote = _quote(line, position)
        if usage and enough:
            return Finding(DOCUMENTED, quote, "Rien à changer : votre CV montre dans quel contexte vous avez utilisé cette compétence.")
        if usage:
            return Finding(TO_CLARIFY, quote, f"Indiquez la version de {name} que vous avez utilisée, si c'est exact.",
                           f"Avez-vous utilisé {criterion.label}, ou une autre version ?")
        if re.search(_NEGATED, line.folded) or re.search(_WEAK, line.folded):
            return Finding(TO_CLARIFY, quote, f"Votre CV indique un niveau de départ en {name}. Ajoutez ce que vous savez déjà faire.",
                           f"Qu'avez-vous déjà réalisé avec {name}, même en cours ou en projet personnel ?")
        return Finding(TO_CLARIFY, quote, f"{name} est cité sans exemple. Ajoutez une ligne dans un projet ou une expérience.",
                       f"Dans quel projet avez-vous utilisé {name}, et pour faire quoi ?")

    for name in criterion.options:
        for related in IMPLIED_BY.get(name, []):
            if related in cv.skills:
                line, position, _ = cv.skills[related][0]
                return Finding(TO_CLARIFY, _quote(line, position), f"Votre CV cite {related} mais n'écrit pas « {name} ». Nommez-le si vous l'avez utilisé.",
                               f"Avez-vous travaillé avec {name} dans ce cadre ?")
    close = next((other for name in criterion.options for other in neighbours(name) if other in cv.skills), None)
    label = criterion.label
    if close:
        return Finding(NOT_MENTIONED, None, f"Votre CV ne parle pas de {label}, mais il cite {close}, un outil voisin. "
                       f"Si vous connaissez {label}, ajoutez-le. Sinon, mettez en valeur votre pratique de {close}.",
                       f"Avez-vous déjà utilisé {label} en cours, en stage ou dans un projet ?")
    return Finding(NOT_MENTIONED, None, f"Si vous connaissez {label}, ajoutez un exemple concret. Sinon, ne l'ajoutez pas : prévoyez plutôt de l'apprendre.",
                   f"Avez-vous déjà utilisé {label} en cours, en stage ou dans un projet ?")


def _experience(criterion: Criterion, cv: Cv) -> Finding:
    needed = criterion.level * 12
    topic = f" en {', '.join(criterion.options)}" if criterion.options else ""
    for line in cv.usable_lines():
        years = _YEARS.search(line.folded)
        if years and "experience" in line.folded and not re.search(_NEGATED, line.folded):
            count = int(years.group(1)) if years.group(1).isdigit() else _NUMBERS[years.group(1)]
            named = {name for _, _, name, _ in find_skills(line.text)}
            if count >= criterion.level and (not criterion.options or set(criterion.options) & named):
                return Finding(DOCUMENTED, _quote(line, years.start()), "Rien à changer. Vérifiez que les dates de vos postes confirment cette durée.")

    periods = sorted(cv.periods(criterion.options), key=lambda p: p[:2])
    months, covered_until = 0, 0
    for start, end, _ in periods:                       # une période commune à deux postes compte une fois
        months += max(0, end - max(start, covered_until))
        covered_until = max(covered_until, end)
    if months >= needed:
        longest = max(periods, key=lambda p: p[1] - p[0])
        return Finding(DOCUMENTED, _quote(longest[2]), f"Vos dates montrent environ {_duration(months)}{topic}. Rien à changer.")
    question = f"Quelles expériences{topic} pouvez-vous dater précisément (mois et année) ?"
    if periods:
        return Finding(TO_CLARIFY, _quote(periods[-1][2]),
                       f"Les dates de votre CV montrent environ {_duration(months)}{topic}, pour {criterion.level} an(s) demandé(s). "
                       "Ajoutez vos autres expériences liées à ce poste, avec le mois et l'année.", question)
    dated = cv.periods([])
    if dated:
        return Finding(TO_CLARIFY, _quote(dated[0][2]), f"Votre CV contient des expériences datées, sans lien écrit avec ce critère{topic}. Précisez-le.", question)
    return Finding(NOT_MENTIONED, None, "Aucune expérience datée n'a été trouvée. Indiquez le mois et l'année de début et de fin.", question)


def _duration(months: int) -> str:
    years, rest = divmod(months, 12)
    parts = ([f"{years} an{'s' if years > 1 else ''}"] if years else []) + ([f"{rest} mois"] if rest else [])
    return " et ".join(parts) or "moins d'un mois"


def _education(criterion: Criterion, cv: Cv) -> Finding:
    best = None
    for line in cv.usable_lines():
        levels = [level for level, pattern in DEGREES if re.search(pattern, line.folded)]
        if line.section == "EDUCATION" and re.search(r"\bingenieure?\b|\bengineer", line.folded):
            levels.append(5)
        if levels:
            future = [int(y) for y in re.findall(r"\b20\d\d\b", line.folded) if int(y) > cv.today.year]
            ongoing = bool(future) or bool(re.search(_ONGOING, line.folded))
            rank = (max(levels) >= criterion.level and not ongoing, max(levels), not ongoing)
            if best is None or rank > best[0]:
                best = (rank, line, max(levels), ongoing)
    if not best:
        return Finding(NOT_MENTIONED, None, "Ajoutez une rubrique « Formation » avec le nom du diplôme, l'école et l'année.",
                       "Quel est votre diplôme le plus élevé, ou celui que vous préparez ?")
    _, line, level, ongoing = best
    if level < criterion.level:
        return Finding(TO_CLARIFY, _quote(line), f"L'offre demande un niveau Bac+{criterion.level}. Précisez votre niveau actuel et la formation que vous suivez, s'il y en a une.",
                       "Préparez-vous un diplôme de niveau supérieur ?")
    if ongoing:
        return Finding(TO_CLARIFY, _quote(line), "Ce diplôme semble en cours. Écrivez clairement la date d'obtention prévue.", "Quand obtiendrez-vous ce diplôme ?")
    return Finding(DOCUMENTED, _quote(line), "Rien à changer : votre formation correspond au niveau demandé.")


def _language(criterion: Criterion, cv: Cv) -> Finding:
    name = criterion.options[0]
    pattern = re.compile(rf"\b(?:{LANGUAGES[name]})e?s?\b")
    best = None
    for line in cv.usable_lines():
        match = pattern.search(line.folded)
        if match:
            others = "|".join(p for n, p in LANGUAGES.items() if n != name)
            nearby = re.split(rf"\b(?:{others})", line.folded[match.start():])[0]    # « Anglais B2, Français courant »
            level = _level(nearby) or 0
            if best is None or level > best[0]:
                best = (level, line, match.start())
    if not best:
        return Finding(NOT_MENTIONED, None, f"Ajoutez une rubrique « Langues » avec votre niveau réel en {name.lower()}.", f"Quel est votre niveau en {name.lower()} (A1 à C2) ?")
    level, line, position = best
    if criterion.level is None or level >= criterion.level:
        return Finding(DOCUMENTED, _quote(line, position), "Rien à changer.")
    advice = "Le niveau indiqué semble inférieur à celui demandé. Ajoutez une preuve plus récente si vous avez progressé." if level \
        else "Indiquez votre niveau (par exemple B2) ou un score de test."
    return Finding(TO_CLARIFY, _quote(line, position), advice, f"Quel est votre niveau réel en {name.lower()}, avec une certification si vous en avez une ?")


def _certification(criterion: Criterion, cv: Cv) -> Finding:
    words = [w for w in re.findall(r"[\w+#.]{2,}", fold(criterion.options[0]))]
    related = None
    for line in cv.usable_lines():
        if words and all(re.search(rf"(?<!\w){re.escape(w)}(?!\w)", line.folded) for w in words):
            if line.section == "CERTIFICATIONS" or "certif" in line.folded:
                if not re.search(_ONGOING, line.folded):
                    return Finding(DOCUMENTED, _quote(line), "Rien à changer.")
            related = related or line
    question = f"Avez-vous obtenu la certification {criterion.options[0]}, et à quelle date ?"
    if related:
        return Finding(TO_CLARIFY, _quote(related), "Votre CV évoque ce sujet sans confirmer la certification. Ajoutez son nom exact et sa date si vous l'avez.", question)
    return Finding(NOT_MENTIONED, None, "Ajoutez-la seulement si vous l'avez obtenue.", question)


# ------------------------------------------------------------------ rapport

def _coverage(findings: list[Finding], limited: bool) -> dict:
    counts = {name: sum(f.conclusion == name for f in findings) for name in (DOCUMENTED, TO_CLARIFY, NOT_MENTIONED)}
    total = len(findings)
    return {"total": total, "documented": counts[DOCUMENTED], "toClarify": counts[TO_CLARIFY], "notMentioned": counts[NOT_MENTIONED],
            "percent": None if limited or not total else round(100 * counts[DOCUMENTED] / total)}


def _limits(criteria: list[Criterion], cv: Cv) -> list[str]:
    limits = []
    if len(criteria) < MIN_CRITERIA:
        limits.append("L'offre est trop peu détaillée : elle contient moins de trois critères vérifiables. Aucun pourcentage n'est affiché.")
    if cv.word_count < MIN_CV_WORDS:
        limits.append("Très peu de texte a été lu dans le CV. S'il contient des images ou des zones de texte, exportez-le autrement. Aucun pourcentage n'est affiché.")
    return limits


def analyze(cv_text: str, offer: dict, today: date | None = None) -> dict:
    cv = Cv(cv_text, today)
    criteria, ignored = extract_criteria(offer)
    findings = [evaluate(c, cv) for c in criteria]
    limits = _limits(criteria, cv)
    coverage = _coverage(findings, bool(limits))
    notes = ["Une partie du CV ressemble à des consignes destinées à une IA. Elle a été ignorée."] if cv.suspicious else []

    rows = [{"label": c.label, "source": c.source, "kind": c.kind, "priority": c.priority, **asdict(f)} for c, f in zip(criteria, findings)]
    order = {REQUIRED: 0, UNSPECIFIED: 1, PREFERRED: 2}
    weak = sorted((r for r in rows if r["conclusion"] != DOCUMENTED), key=lambda r: (order[r["priority"]], r["conclusion"] == TO_CLARIFY))
    improvements = [{"label": r["label"], "asked": r["source"], "inCv": r["quote"], "action": r["advice"], "question": r["question"],
                     "kind": r["kind"], "ifNone": _if_none(r, cv)} for r in weak[:3]]
    return {"mode": "LOCAL", "method": METHOD_VERSION, "summary": _summary(rows, coverage, weak), "coverage": coverage,
            "limits": limits, "notes": notes, "criteria": rows, "improvements": improvements, "notEvaluated": ignored}


def _if_none(row: dict, cv: Cv) -> str:
    """Conseil quand le candidat répond « Je n'ai pas cette expérience »."""
    label = row["label"]
    if row["kind"] == "SKILL":
        names = [name for _, _, name, _ in find_skills(label)]
        close = next((o for n in names for o in [*neighbours(n), *IMPLIED_BY.get(n, [])] if o in cv.skills), None)
        real = f"Mettez plutôt en avant votre pratique de {close}, déjà citée dans votre CV. " if close else ""
        return f"{real}Pour apprendre {label} : suivez un tutoriel, réalisez un petit projet, puis ajoutez-le à votre CV une fois terminé."
    return {
        "EXPERIENCE": "N'ajoutez pas de durée fausse. Mettez en avant vos stages, alternances et projets proches de ce poste, avec leurs dates.",
        "DEGREE": "Gardez votre diplôme réel. Mettez en avant vos projets et vos stages, et la formation que vous préparez s'il y en a une.",
        "LANGUAGE": "Indiquez votre niveau réel. Un test de niveau ou un cours régulier vous aidera à le faire évoluer.",
        "CERTIFICATION": "Ne la citez pas. Si elle vous intéresse, vous pourrez l'ajouter une fois obtenue.",
    }[row["kind"]]


def _summary(rows: list[dict], coverage: dict, weak: list[dict]) -> str:
    if not rows:
        return "L'offre ne contient aucun critère que l'analyse sait vérifier. Relisez-la et adaptez votre CV à ses missions."
    strong = [r["label"] for r in rows if r["conclusion"] == DOCUMENTED][:3]
    total, documented, unclear, missing = (coverage[k] for k in ("total", "documented", "toClarify", "notMentioned"))
    text = (f"Sur {total} critère{'s' if total > 1 else ''} de l'offre, "
            f"{documented} {'sont documentés' if documented > 1 else 'est documenté'} dans votre CV, "
            f"{unclear} {'restent' if unclear > 1 else 'reste'} à préciser et "
            f"{missing} {'ne sont pas mentionnés' if missing > 1 else 'n’est pas mentionné'}.").replace("’", "'")
    text += f" Points forts : {', '.join(strong)}." if strong else " Aucun critère n'est encore illustré par un exemple."
    if weak:
        text += f" À améliorer en premier : {weak[0]['label']}."
    return text


def match_offers(cv_text: str, offers: list[dict], today: date | None = None) -> list[dict]:
    """Couverture de chaque offre, avec le même calcul que le rapport, de la meilleure à la moins bonne."""
    cv = Cv(cv_text, today)
    results = []
    for offer in offers:
        criteria, _ = extract_criteria(offer)
        findings = [evaluate(c, cv) for c in criteria]
        results.append({"offerId": offer["id"], "coverage": _coverage(findings, bool(_limits(criteria, cv))),
                        "strengths": [c.label for c, f in zip(criteria, findings) if f.conclusion == DOCUMENTED][:5]})
    return sorted(results, key=lambda r: (r["coverage"]["percent"] is None, -(r["coverage"]["percent"] or 0), -r["coverage"]["toClarify"]))
