"""Extraction locale des annonces fournies par les utilisateurs."""
import os
import re
import subprocess
import time
from datetime import datetime

from fastapi import HTTPException

from .vocabulary import find_skills, fold


def read_document(data: bytes) -> str:
    deadline = time.monotonic() + 30

    def run(*args, content=data):
        return subprocess.run(args, input=content, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL,
                              check=True, timeout=max(0.1, deadline - time.monotonic()),
                              env={**os.environ, "OMP_THREAD_LIMIT": "2"}).stdout

    def ocr(image):
        return run("tesseract", "stdin", "stdout", "-l", "fra+eng", content=image).decode()

    if len(data) > 8 * 1024 * 1024:
        raise HTTPException(413)
    try:
        if data.startswith((b"\x89PNG\r\n\x1a\n", b"\xff\xd8\xff")):
            return ocr(data)
        if not data.startswith(b"%PDF-"):
            raise HTTPException(415)
        count = re.search(rb"Pages:\s*(\d+)", run("pdfinfo", "-"))
        if not count or int(count[1]) > 5:
            raise HTTPException(413)
        pages = []
        for i in range(1, int(count[1]) + 1):
            args = ("-f", str(i), "-l", str(i))
            text = run("pdftotext", *args, "-", "-").decode().strip()
            if len(text) < 30:
                image = run("pdftoppm", *args, "-scale-to", "2200", "-singlefile", "-png", "-")
                text = ocr(image)
            pages.append(text)
        return "\n".join(pages)
    except (subprocess.SubprocessError, UnicodeError) as error:
        raise HTTPException(422, "Document illisible ou protégé") from error


def extract_offer(text: str) -> dict:
    if len(text) > 20000:
        raise HTTPException(413)
    lines = [line.strip() for line in text.splitlines() if line.strip()]
    if not lines or len(" ".join(lines)) < 12:
        raise HTTPException(422)
    description = "\n".join(lines)
    if re.fullmatch(r"https?://\S+", description, re.IGNORECASE):
        raise HTTPException(422, "Collez le texte de l’annonce")
    normalized = fold(description)

    def field(labels):
        for line in lines:
            match = re.match(rf"^(?:{labels})\s*[:\-–]\s*", fold(line))
            if match:
                return line[match.end():][:255]
        return ""

    def date(labels):
        value = field(labels)[:10]
        for fmt in ("%d/%m/%Y", "%Y-%m-%d", "%d-%m-%Y"):
            try:
                return datetime.strptime(value, fmt).date().isoformat()
            except ValueError:
                continue
        return ""

    def choice(patterns):
        matches = [key for key, pattern in patterns.items() if re.search(rf"\b(?:{pattern})\b", normalized)]
        return matches[0] if len(matches) == 1 else None

    link = re.search(r"https://(?:[a-z-]+\.)?linkedin\.com/jobs/view/(?:[^\s/]+-)?(\d+)/?", description)
    identifier = link[1] if link else None
    title = field("intitule(?: du poste)?|poste|titre|job title|position")
    if not title and len(lines) > 1 and len(lines[0]) <= 100 and ":" not in lines[0]:
        title = lines[0]
    skills = dict.fromkeys(name for _, _, name, _ in find_skills(description))
    return dict(linkedinId=identifier,
                linkedinUrl=f"https://www.linkedin.com/jobs/view/{identifier}/" if identifier else "",
                title=title, companyName=field("entreprise|societe|employeur|company|employer"),
                location=field("lieu|ville|localisation|location"), description=description,
                skills=", ".join(skills), qualifications="", employmentType="",
                datePosted=date("publication|date de publication|publiee? le|date posted"),
                validThrough=date("date limite(?: de candidature)?|deadline|cloture|closing date"),
                contractType=choice({"CDI": "cdi", "CDD": "cdd", "INTERNSHIP": "stage|internship",
                                     "FREELANCE": "freelance|independant"}),
                remoteMode=choice({"HYBRID": "hybride?", "REMOTE": "remote|teletravail|a distance",
                                   "ONSITE": "sur site|presentiel|on[- ]?site"}))
