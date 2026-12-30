"""Service interne d'analyse de CV : appelé par candidate-service, sans route dans le Gateway.

Il ne garde rien : ni fichier, ni texte, ni rapport.
"""
from __future__ import annotations

import re
from fastapi import FastAPI, File, Form, HTTPException, UploadFile
from .vocabulary import fold
from pydantic import BaseModel, Field, TypeAdapter, ValidationError

from .analyzer import analyze, match_offers
from .documents import UnreadableCv, extract_text
from .rewriter import provider, rewrite

from .offer_import import extract_offer, read_document

app = FastAPI(title="SmartRecruitment - Agent CV", version="1.0")


class Offer(BaseModel):
    id: int
    title: str = ""
    description: str | None = ""
    requiredSkills: list[str] = []


class Notes(BaseModel):
    criterion: str = Field(max_length=300)
    what: str = Field(min_length=3, max_length=500)
    where: str = Field("", max_length=150)
    result: str = Field("", max_length=300)
    useAi: bool = False


def _text(file: UploadFile) -> str:
    try:
        return extract_text(file.file.read())
    except UnreadableCv as error:
        raise HTTPException(422, {"code": error.code, "message": error.message}) from error


def _parse(schema, value: str):
    try:
        return TypeAdapter(schema).validate_json(value)
    except ValidationError as error:
        raise HTTPException(400, "Offre invalide") from error


@app.get("/health")
def health() -> dict:
    return {"status": "UP"}


@app.post("/offer-import")
def import_offer(file: UploadFile | None = File(None), text: str = Form("")):
    if file:
        text = read_document(file.file.read(8 * 1024 * 1024 + 1))
    return extract_offer(text)


@app.post("/company-check")
def company_check(file: UploadFile, name: str = Form(...), registration: str = Form(...)):
    data = file.file.read(4 * 1024 * 1024 + 1)
    if not data.startswith(b"%PDF-") or len(data) > 4 * 1024 * 1024:
        raise HTTPException(415)
    text = fold(read_document(data))
    words = re.findall(r"[^\W_]+", fold(name))
    if not words or not re.search(r"(?<!\w)" + r"[\W_]+".join(words) + r"(?!\w)", text):
        raise HTTPException(422, "Nom absent du justificatif")
    identifier = re.sub("[^a-z0-9]", "", fold(registration))
    if not identifier or not re.search(r"(?<!\w)" + r"[ .\-/]*".join(identifier) + r"(?!\w)", text):
        raise HTTPException(422, "Identifiant absent du justificatif")
    return {"matched": True}


@app.post("/analyze")
def analyze_cv(file: UploadFile = File(...), offer: str = Form(...)) -> dict:
    return analyze(_text(file), _parse(Offer, offer).model_dump())


@app.post("/match")
def match_cv(file: UploadFile = File(...), offers: str = Form(...)) -> list[dict]:
    parsed = _parse(list[Offer], offers)
    return match_offers(_text(file), [offer.model_dump() for offer in parsed])


@app.get("/provider")
def ai_provider() -> dict:
    return {"name": provider()}


@app.post("/reformulate")
def reformulate(notes: Notes) -> dict:
    return rewrite(notes.criterion, notes.what, notes.where, notes.result, notes.useAi)
