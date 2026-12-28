import httpx
import pytest
from fastapi.testclient import TestClient

from app import rewriter
from app.main import app

client = TestClient(app)
NOTES = {"criterion": "RabbitMQ", "where": "projet JEE", "what": "envoi des notifications avec RabbitMQ", "result": ""}
LOCAL = "Projet JEE : envoi des notifications avec RabbitMQ"


@pytest.fixture(params=["gemini", "openai"])
def ai(request, monkeypatch):
    """Faux fournisseur : aucun appel réel."""
    for name, value in {"AI_PROVIDER": request.param, "AI_API_KEY": "cle", "AI_MODEL": "modele"}.items():
        monkeypatch.setenv(name, value)
    calls = []

    def install(text=None, error=None):
        def post(url, **kwargs):
            calls.append(str(kwargs["json"]))
            if error:
                raise error
            body = {"candidates": [{"content": {"parts": [{"text": text}]}}]} if request.param == "gemini" else \
                {"output": [{"type": "reasoning"}, {"type": "message", "content": [{"type": "output_text", "text": text}]}]}
            return httpx.Response(200, json=body, request=httpx.Request("POST", url))
        monkeypatch.setattr(rewriter.httpx, "post", post)
        return calls
    return install


def rewrite(**changes):
    return client.post("/reformulate", json={**NOTES, **changes}).json()


def test_local_without_key(monkeypatch):
    monkeypatch.delenv("AI_API_KEY", raising=False)
    assert client.get("/provider").json() == {"name": None}
    answer = rewrite(useAi=True)
    assert answer["text"] == LOCAL and answer["mode"] == "LOCAL" and answer["warning"] is None
    assert "ne cite pas" in rewrite(what="envoi des notifications")["warning"]


def test_nothing_is_sent_without_consent(ai):
    calls = ai("autre")
    assert rewrite()["mode"] == "LOCAL" and calls == []


def test_ai_version_and_masked_contact(ai):
    calls = ai("Mise en place de l'envoi des notifications avec RabbitMQ (projet JEE)")
    answer = rewrite(useAi=True, result="contact lina@example.com 06 11 22 33 44")
    assert answer["mode"] != "LOCAL" and answer["text"].startswith("Mise en place")
    assert "lina@" not in calls[0] and "06 11" not in calls[0]


def test_invented_facts_are_refused(ai):
    for invented in ("Envoi de 10000 notifications avec RabbitMQ", "Envoi de notifications avec RabbitMQ et Kafka"):
        ai(invented)
        answer = rewrite(useAi=True)
        assert answer["text"] == LOCAL and answer["mode"] == "LOCAL" and "ajoutait" in answer["notice"]


def test_provider_failure_keeps_local_version(ai):
    ai(error=httpx.ConnectTimeout("lent"))
    answer = rewrite(useAi=True)
    assert answer["text"] == LOCAL and "ne répond pas" in answer["notice"]
