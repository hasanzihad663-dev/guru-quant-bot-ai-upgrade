"""Grounded AI Assistant combining live quant analysis with optional LLM reasoning."""

from __future__ import annotations

import json
from typing import Any, Optional

import httpx
from sqlalchemy.orm import Session

from app.config import get_settings
from app.services.market_data import resolve_provider_key


def answer_question(
    question: str,
    grounded_context: Optional[dict[str, Any]],
    db: Optional[Session] = None,
    user_id: Optional[str] = None,
) -> tuple[str, str]:
    settings = get_settings()
    provider = settings.ai_provider.lower()
    context_str = json.dumps(grounded_context, default=str, indent=2) if grounded_context else "No live market snapshot attached."

    system_msg = (
        "You are GURU Quant Bot's risk-aware trading analytics assistant. "
        "Base all numbers strictly on the provided live market snapshot. "
        "Never invent prices, guarantee profits, or override a WAIT signal without stating the uncertainty. "
        "Keep answers concise and actionable with risk management reminders."
    )
    user_msg = f"Live Market Analysis Snapshot:\n{context_str}\n\nUser Question:\n{question}"

    if provider == "gemini":
        api_key = resolve_provider_key(db, user_id, "gemini", settings.gemini_api_key)
        if api_key:
            try:
                url = f"https://generativelanguage.googleapis.com/v1beta/models/{settings.gemini_model}:generateContent"
                payload = {
                    "contents": [{"parts": [{"text": f"{system_msg}\n\n{user_msg}"}]}],
                    "generationConfig": {"temperature": 0.25},
                }
                with httpx.Client(timeout=settings.ai_http_timeout_seconds) as client:
                    resp = client.post(url, params={"key": api_key}, json=payload)
                if resp.status_code == 200:
                    data = resp.json()
                    text = data["candidates"][0]["content"]["parts"][0]["text"].strip()
                    return text, f"gemini:{settings.gemini_model}"
            except Exception:
                pass

    if provider == "openai":
        api_key = resolve_provider_key(db, user_id, "openai", settings.openai_api_key)
        if api_key:
            try:
                url = "https://api.openai.com/v1/chat/completions"
                payload = {
                    "model": settings.openai_model,
                    "temperature": 0.25,
                    "messages": [
                        {"role": "system", "content": system_msg},
                        {"role": "user", "content": user_msg},
                    ],
                }
                with httpx.Client(timeout=settings.ai_http_timeout_seconds) as client:
                    resp = client.post(url, headers={"Authorization": f"Bearer {api_key}"}, json=payload)
                if resp.status_code == 200:
                    data = resp.json()
                    text = data["choices"][0]["message"]["content"].strip()
                    return text, f"openai:{settings.openai_model}"
            except Exception:
                pass

    # Honest fallback grounded purely in real deterministic engine data (no LLM key configured)
    if grounded_context:
        reasons_txt = "; ".join(grounded_context.get("reasons", [])[:4])
        answer = (
            f"Quant Engine Summary for {grounded_context.get('symbol')} ({grounded_context.get('timeframe')}):\n"
            f"• Signal: {grounded_context.get('action')} ({grounded_context.get('confidence')}% confidence)\n"
            f"• Trend: {grounded_context.get('trend')}\n"
            f"• Entry: {grounded_context.get('entry_price')} | SL: {grounded_context.get('stop_loss')} | TP: {grounded_context.get('take_profit')}\n"
            f"• Key reasons: {reasons_txt}\n\n"
            f"(Note: Conversational LLM key is not configured on the server; add GEMINI_API_KEY or OPENAI_API_KEY in backend .env for free-form AI Q&A.)"
        )
        return answer, "quant_engine_only"

    return (
        "No LLM API key is configured on the server and no live market snapshot could be fetched. "
        "Please configure GEMINI_API_KEY or OPENAI_API_KEY in backend .env or retry with a live Crypto symbol.",
        "unconfigured",
    )
