"""Service interne d'analyse de CV : appelé par candidate-service, sans route dans le Gateway.

Il ne garde rien : ni fichier, ni texte, ni rapport.
"""
from __future__ import annotations

from fastapi import FastAPI, File, Form, HTTPException, UploadFile
from pydantic import BaseModel, TypeAdapter, ValidationError

from .analyzer import analyze, match_offers
from .documents import UnreadableCv, extract_text

app = FastAPI(title="SmartRecruitment - Agent CV", version="1.0")


class Offer(BaseModel):
    id: int
    title: str = ""
    description: str | None = ""
    requiredSkills: list[str] = []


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


@app.post("/analyze")
def analyze_cv(file: UploadFile = File(...), offer: str = Form(...)) -> dict:
    return analyze(_text(file), _parse(Offer, offer).model_dump())


@app.post("/match")
def match_cv(file: UploadFile = File(...), offers: str = Form(...)) -> list[dict]:
    parsed = _parse(list[Offer], offers)
    return match_offers(_text(file), [offer.model_dump() for offer in parsed])
