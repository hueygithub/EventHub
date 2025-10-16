from fastapi import FastAPI, HTTPException, Path
from pydantic import BaseModel
from transformers import pipeline
from typing import Dict, List, Annotated

app = FastAPI(title="Moderation (one port, 3 endpoints)")

# HF model IDs
MODEL_MAP: Dict[str, str] = {
    "detoxify":   "unitary/unbiased-toxic-roberta",              # multilingual detoxify
    "twitter":    "cardiffnlp/twitter-roberta-base-offensive",   # twitter offensive
    "dehatebert": "Hate-speech-CNERG/dehatebert-mono-english",   # hate speech
}

# Load all 3 at startup (needs RAM).
pipes: Dict[str, any] = {}

class TextIn(BaseModel):
    text: str

def _normalize(raw):
    # HF pipeline with top_k=None may return nested list
    if isinstance(raw, list) and raw and isinstance(raw[0], list):
        preds = raw[0]
    else:
        preds = raw
    return [{"label": p["label"], "score": float(p["score"])} for p in preds]

@app.on_event("startup")
def load_models():
    for name, model_id in MODEL_MAP.items():
        clf = pipeline(
            "text-classification",
            model=model_id,
            tokenizer=model_id,
            top_k=None,
            truncation=True
        )
        _ = clf("warmup")   # warm-up to reduce first-call latency
        pipes[name] = clf

@app.get("/healthz")
def healthz():
    return {"status": "ok", "models_loaded": list(pipes.keys())}

@app.get("/models")
def list_models():
    return {"models": [{"name": k, "model_id": v} for k, v in MODEL_MAP.items()]}

# --- Put static endpoints BEFORE the dynamic one ---

@app.post("/moderate/decision")
def moderate_decision(inp: TextIn):
    """
    Return only the highest 'bad' (harmful) score among all models.
    """
    THRESH = 0.60

    # --- Detoxify ---
    raw = pipes["detoxify"](inp.text)
    preds = _normalize(raw)
    harm_labels = {"toxicity","severe_toxicity","threat","insult","identity_attack"}
    detox_map = {p["label"].lower(): p["score"] for p in preds}
    detox_harm = max((detox_map.get(l, 0.0) for l in harm_labels), default=0.0)

    # --- Twitter Offensive ---
    raw = pipes["twitter"](inp.text)
    preds = _normalize(raw)
    tw_map = {p["label"].upper(): p["score"] for p in preds}
    tw_harm = tw_map.get("OFFENSIVE", 0.0)

    # --- DeHateBERT ---
    raw = pipes["dehatebert"](inp.text)
    preds = _normalize(raw)
    dh_map = {p["label"].upper(): p["score"] for p in preds}
    dh_harm = dh_map.get("HATE", 0.0)

    # --- Pick highest harmful score across all models ---
    highest_score = max(detox_harm, tw_harm, dh_harm)
    source = max(
        [("detoxify", detox_harm), ("twitter", tw_harm), ("dehatebert", dh_harm)],
        key=lambda x: x[1]
    )[0]

    flagged = highest_score >= THRESH

    return {
        "text": inp.text,
        "flagged": flagged,
        "threshold": THRESH,
        "model": source,
        "score": round(highest_score, 4)
    }


@app.post("/moderate/all")
def moderate_all(inp: TextIn):
    results = {}
    for name in pipes.keys():
        raw = pipes[name](inp.text)
        results[name] = {"model": MODEL_MAP[name], "predictions": _normalize(raw)}
    return {"text": inp.text, "results": results}

# Dynamic endpoint restricted to allowed model names ONLY
@app.post("/moderate/{model}")
def moderate_one(
    model: Annotated[str, Path(pattern="^(detoxify|twitter|dehatebert)$")],
    inp: TextIn
):
    raw = pipes[model](inp.text)
    return {"model": MODEL_MAP[model], "predictions": _normalize(raw)}
