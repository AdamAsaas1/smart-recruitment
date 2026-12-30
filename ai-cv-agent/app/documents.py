"""Lecture du texte d'un CV (PDF ou DOCX)."""
from __future__ import annotations

import re
import zipfile
from io import BytesIO

from docx import Document
from docx.table import Table
from docx.text.paragraph import Paragraph
from pypdf import PdfReader

MAX_PAGES = 15
MAX_CHARS = 60_000
MAX_UNZIPPED = 50 * 1024 * 1024


class UnreadableCv(Exception):
    """Le message est affiché tel quel au candidat."""

    def __init__(self, code: str, message: str):
        super().__init__(message)
        self.code = code
        self.message = message


def extract_text(content: bytes) -> str:
    if content.startswith(b"%PDF-"):
        text = _read_pdf(content)
    elif content.startswith(b"PK"):
        text = _read_docx(content)
    else:
        raise UnreadableCv("FORMAT", "Format non accepté : importez un fichier PDF ou DOCX.")

    if len(re.findall(r"\w{2,}", text)) < 8:
        raise UnreadableCv(
            "SCANNED",
            "Aucun texte lisible dans ce document : il s'agit sans doute d'un scan ou d'une image. "
            "Exportez votre CV en PDF depuis Word, Google Docs ou Canva, ou importez la version DOCX.",
        )
    return text[:MAX_CHARS]


def _read_pdf(content: bytes) -> str:
    try:
        reader = PdfReader(BytesIO(content))
        if reader.is_encrypted and not reader.decrypt(""):
            raise UnreadableCv(
                "PASSWORD",
                "Ce PDF est protégé par un mot de passe. Enregistrez une copie sans protection, puis importez-la.",
            )
        return "\n".join(page.extract_text() or "" for page in reader.pages[:MAX_PAGES])
    except UnreadableCv:
        raise
    except Exception as error:  # pypdf lève des erreurs très variées sur un fichier abîmé
        raise _damaged() from error


def _read_docx(content: bytes) -> str:
    try:
        with zipfile.ZipFile(BytesIO(content)) as archive:
            if sum(info.file_size for info in archive.infolist()) > MAX_UNZIPPED:
                raise _damaged()
        lines: list[str] = []
        for block in Document(BytesIO(content)).iter_inner_content():
            if isinstance(block, Paragraph):
                lines.append(block.text)
            elif isinstance(block, Table):
                for row in block.rows:
                    cells = list(dict.fromkeys(cell.text.strip() for cell in row.cells))
                    lines.extend(line for cell in cells for line in cell.splitlines())
        return "\n".join(lines)
    except UnreadableCv:
        raise
    except Exception as error:
        raise _damaged() from error


def _damaged() -> UnreadableCv:
    return UnreadableCv(
        "UNREADABLE",
        "Ce fichier est illisible ou abîmé. Ouvrez-le sur votre ordinateur, enregistrez-le de nouveau, puis importez-le.",
    )
