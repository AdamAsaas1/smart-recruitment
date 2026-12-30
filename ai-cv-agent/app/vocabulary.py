"""Vocabulaire français / anglais : compétences, synonymes et mots clés.

La liste des compétences part de celle de l'agent IA de Chafiq MOUYAH.
"""
from __future__ import annotations

import re
import unicodedata


def fold(text: str) -> str:
    """Minuscules sans accents, en gardant la même longueur (les positions restent valables)."""
    out = []
    for char in text:
        base = unicodedata.normalize("NFD", char)[0].lower()
        out.append("'" if base == "’" else base if len(base) == 1 else char)
    return "".join(out)


# nom affiché -> autres écritures
SKILLS: dict[str, list[str]] = {
    "Java": [], "Spring": ["spring framework"], "Spring Boot": ["springboot"], "Spring Cloud": [],
    "Spring Security": [], "Spring Batch": [], "Hibernate": [], "JPA": [], "Maven": [], "Gradle": [],
    "JUnit": [], "Mockito": [], "Microservices": ["microservice", "micro-services", "micro-service", "micro services"],
    "Python": [], "FastAPI": [], "Django": [], "Node.js": ["nodejs", "node js"], "NestJS": [],
    "PHP": [], "Laravel": [], "Symfony": [], "C#": ["c sharp"], ".NET": ["dotnet", "asp.net"], "C++": [],
    "GraphQL": [], "gRPC": [], "Swagger": ["openapi"], "WebSocket": ["websockets"],
    "API REST": ["rest api", "restful", "apis rest", "rest apis", "services rest", "web services rest"],
    "React": ["react.js", "reactjs"], "Angular": ["angularjs"], "Vue.js": ["vue", "vuejs"], "Next.js": ["nextjs"],
    "TypeScript": [], "JavaScript": [], "HTML": ["html5"], "CSS": ["css3"], "Tailwind": ["tailwindcss", "tailwind css"],
    "Bootstrap": [], "PostgreSQL": ["postgres"], "MySQL": [], "MariaDB": [], "Oracle": [],
    "SQL Server": ["mssql"], "MongoDB": ["mongo"], "Redis": [], "Elasticsearch": [], "SQL": [], "NoSQL": [],
    "RabbitMQ": ["rabbit mq"], "Kafka": ["apache kafka"], "Docker": ["docker compose", "docker-compose"],
    "Kubernetes": ["k8s"], "CI/CD": ["ci / cd", "integration continue", "continuous integration", "deploiement continu"],
    "Jenkins": [], "GitHub Actions": [], "GitLab CI": ["gitlab-ci", "gitlab ci/cd"], "AWS": ["amazon web services"],
    "Azure": [], "GCP": ["google cloud"], "Terraform": [], "Ansible": [], "Linux": ["unix"], "Nginx": [],
    "Prometheus": [], "Grafana": [], "Keycloak": [], "OAuth2": ["oauth 2", "oauth 2.0", "oauth2.0"],
    "JWT": ["json web token", "json web tokens"], "SonarQube": ["sonar"], "Eureka": [], "Resilience4J": [],
    "Machine Learning": ["apprentissage automatique"], "Deep Learning": ["apprentissage profond"],
    "NLP": ["traitement du langage naturel"], "LLM": ["llms"], "TensorFlow": [], "PyTorch": [],
    "Scikit-learn": ["sklearn", "scikit learn"], "Pandas": [], "NumPy": [], "Hadoop": [], "Hive": [],
    "Power BI": ["powerbi"], "Tableau Software": [], "ETL": [], "RAG": [], "LangChain": [], "Flutter": [],
    "React Native": [], "Kotlin": [], "Android": [], "iOS": [], "Scrum": [], "Agile": ["agilite", "methodes agiles"],
    "Kanban": [], "Jira": [], "Git": [], "GitHub": [], "GitLab": [], "TDD": ["test driven development"], "DDD": [],
    "UML": [], "Excel": [], "SAP": [], "Odoo": [], "Figma": [], "Photoshop": [], "SEO": [],
    "Tests unitaires": ["unit tests", "unit testing", "test unitaire"],
}
# mots courants : reconnus seulement avec leur majuscule habituelle
CASED = {"Go": r"Go(?:lang)?|golang", "Vite": "Vite(?=[^a-z]*(?:[,;/|)]|$))", "Spark": "Spark", "Dart": "Dart",
         "Swift": "Swift", "Flask": "Flask", "Express": r"Express(?:\.js|JS)?", "API REST": "REST"}

# la compétence demandée est liée à celles-ci, sans être écrite
IMPLIED_BY = {
    "Java": ["Spring Boot", "Spring", "Spring Cloud", "Spring Batch", "Hibernate", "JPA"],
    "Spring": ["Spring Boot", "Spring Cloud", "Spring Security", "Spring Batch"],
    "SQL": ["PostgreSQL", "MySQL", "MariaDB", "Oracle", "SQL Server"],
    "JavaScript": ["TypeScript", "React", "Angular", "Vue.js", "Node.js"],
    "TypeScript": ["Angular"], "CI/CD": ["Jenkins", "GitHub Actions", "GitLab CI"],
    "Agile": ["Scrum", "Kanban"], "Git": ["GitHub", "GitLab"],
    "Machine Learning": ["Scikit-learn", "TensorFlow", "PyTorch", "Deep Learning"],
}
# technologies voisines : utiles pour un conseil, jamais comptées comme preuve
FAMILIES = [
    ["RabbitMQ", "Kafka"], ["React", "Angular", "Vue.js", "Next.js"],
    ["PostgreSQL", "MySQL", "MariaDB", "Oracle", "SQL Server"], ["Docker", "Kubernetes"],
    ["Jenkins", "GitHub Actions", "GitLab CI"], ["AWS", "Azure", "GCP"], ["Keycloak", "OAuth2", "JWT", "Spring Security"],
    ["Django", "FastAPI", "Flask"], ["TensorFlow", "PyTorch", "Scikit-learn"], ["Spring Boot", "NestJS", "Django", "Laravel", ".NET"],
    ["Spring Batch", "ETL"], ["GraphQL", "API REST"], ["Flutter", "React Native", "Android", "iOS"],
]

_FORMS = {fold(form): name for name, forms in SKILLS.items() for form in [name, *forms]}
_PATTERN = re.compile(
    r"(?<![a-z0-9+#.])(" + "|".join(re.escape(f) for f in sorted(_FORMS, key=len, reverse=True)) + r")(?![a-z0-9+#])"
)
_CASED = {name: re.compile(rf"(?<![\w.])(?:{pattern})(?!\w)") for name, pattern in CASED.items()}
_VERSION = re.compile(r"\s*(?:v|version)?\s*(\d{1,2})(?:\.\d+)*\+?(?![\d%]|\s*(?:ans|an|mois|years?|months?|projets?|jours?)\b)")


def find_skills(text: str) -> list[tuple[int, int, str, int | None]]:
    """(début, fin, nom, version) de chaque compétence connue, dans l'ordre du texte."""
    folded = fold(text)
    found = [(m.start(), m.end(), _FORMS[m.group(1)]) for m in _PATTERN.finditer(folded)]
    for name, pattern in _CASED.items():
        for m in pattern.finditer(text):
            if not any(start < m.end() and m.start() < end for start, end, _ in found):
                found.append((m.start(), m.end(), name))
    result = []
    for start, end, name in sorted(found):
        version = _VERSION.match(folded, end)
        result.append((start, version.end() if version else end, name, int(version.group(1)) if version else None))
    return result


def neighbours(name: str) -> list[str]:
    return [other for family in FAMILIES if name in family for other in family if other != name]


LANGUAGES = {
    "Français": r"francais|french", "Anglais": r"anglais|english", "Arabe": r"arabe|arabic",
    "Espagnol": r"espagnol|spanish", "Allemand": r"allemand|german", "Italien": r"italien|italian",
}
# niveau -> rang approximatif du cadre européen (A1 = 1 ... C2 = 6)
LEVELS = [
    (r"\bc2\b|bilingue|bilingual|maternelle?|native|natif", 6), (r"\bc1\b|courant|fluent|fluide", 5),
    (r"\bb2\b|professionnel|professional|avance|advanced", 4), (r"\bb1\b|intermediaire|intermediate", 3),
    (r"\ba2\b|scolaire|\bbon niveau\b", 2), (r"\ba1\b|notions?|debutant|beginner|basic|bases", 1),
]
DEGREES = [
    (8, r"doctorat|\bph\.?d\b"),
    (5, r"bac\s*\+\s*5|(?:diplome|ecole|cycle|formation|titre)s? (?:d'|en |d')?\s*ingenieure?s?|(?:engineering|master'?s?) degree"
        r"|(?<!scrum )\bmaster(?:e)?s?\b(?=\s*(?:[12]\b|en\b|in\b|of\b|ou\b|or\b|specialise|professionnel|recherche|[,.;:()/-]|$))"),
    (4, r"bac\s*\+\s*4"), (3, r"bac\s*\+\s*3|\blicence\b(?! (?:logiciel|libre))|\bbachelor"),
    (2, r"bac\s*\+\s*2|\bdut\b|\bbts\b|\bdeug\b|\bdeust\b"),
]
