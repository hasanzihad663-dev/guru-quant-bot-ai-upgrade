"""Real AI Chart Screenshot Scanner (Gemini Vision / OpenAI Vision).

Validates uploaded images using Pillow, extracts real visual metadata, and calls
a configured multimodal Vision model on the backend. If no AI Vision API key is
configured, it strictly reports configuration_required instead of inventing signals.
"""

from __future__ import annotations

import base64
import io
import json
import re
from typing import Any, Optional

import httpx
from PIL import Image
from sqlalchemy.orm import Session

from app.config import get_settings
from app.services.market_data import resolve_provider_key


class ChartScannerError(Exception):
    def __init__(self, message: str, status_code: int = 502) -> None:
        super().__init__(message)
        self.status_code = status_code


VISION_PROMPT = """You are an objective technical trading chart analyst.
Analyze the attached trading chart screenshot strictly from what is visibly shown.
Do NOT invent invisible indicator numbers or exact prices if axes/indicators are unreadable — use null for unreadable numeric fields and explicitly state uncertainty.
Return ONLY valid JSON matching this exact schema:
{
  "action": "BUY" | "SELL" | "WAIT",
  "confidence": 0-100,
  "symbol_detected": "string or null",
  "timeframe_detected": "string or null",
  "trend": "STRONG_UPTREND" | "UPTREND" | "SIDEWAYS" | "DOWNTREND" | "STRONG_DOWNTREND" | "UNKNOWN",
  "entry_price": number or null,
  "stop_loss": number or null,
  "take_profit": number or null,
  "patterns": ["list of visible candlestick/chart patterns"],
  "indicators": {
    "rsi": "visible reading/state or null",
    "macd": "visible reading/state or null",
    "ema": "visible reading/state or null"
  },
  "support_levels": [numbers],
  "resistance_levels": [numbers],
  "reasons": ["concise factual observations strictly grounded in the image"],
  "explanation": "clear risk-aware summary including why WAIT if chart is unclear"
}"""


def validate_and_inspect_image(raw_bytes: bytes, max_mb: int) -> dict[str, Any]:
    if not raw_bytes:
        raise ChartScannerError("Empty image upload.", status_code=400)
    if len(raw_bytes) > max_mb * 1024 * 1024:
        raise ChartScannerError(f"Image exceeds maximum allowed size ({max_mb} MB).", status_code=413)
    try:
        with Image.open(io.BytesIO(raw_bytes)) as img:
            img.verify()
        with Image.open(io.BytesIO(raw_bytes)) as img:
            fmt = (img.format or "UNKNOWN").upper()
            if fmt not in {"PNG", "JPEG", "JPG", "WEBP"}:
                raise ChartScannerError(f"Unsupported image format: {fmt}. Use PNG, JPEG, or WEBP.", status_code=400)
            w, h = img.size
            if w < 120 or h < 120:
                raise ChartScannerError(f"Image resolution too small ({w}x{h}) for chart analysis.", status_code=400)
            mime = f"image/{'jpeg' if fmt in {'JPEG', 'JPG'} else fmt.lower()}"
            return {"width": w, "height": h, "format": fmt, "mime_type": mime}
    except ChartScannerError:
        raise
    except Exception:
        raise ChartScannerError("Invalid or corrupted image file.", status_code=400)


def _extract_json_object(text: str) -> dict[str, Any]:
    cleaned = text.strip()
    if cleaned.startswith("```"):
        cleaned = re.sub(r"^```(?:json)?\s*", "", cleaned)
        cleaned = re.sub(r"\s*```$", "", cleaned)
    start = cleaned.find("{")
    end = cleaned.rfind("}")
    if start == -1 or end == -1 or end <= start:
        raise ChartScannerError("AI Vision provider did not return structured JSON.", status_code=502)
    return json.loads(cleaned[start : end + 1])


def scan_chart_image(
    raw_bytes: bytes,
    filename: str,
    symbol_hint: str = "",
    timeframe_hint: str = "",
    db: Optional[Session] = None,
    user_id: Optional[str] = None,
) -> tuple[dict[str, Any], dict[str, Any], str]:
    settings = get_settings()
    meta = validate_and_inspect_image(raw_bytes, settings.max_image_upload_mb)
    provider = settings.ai_provider.lower()
    prompt_extra = ""
    if symbol_hint or timeframe_hint:
        prompt_extra = f"\nUser hint — Symbol: {symbol_hint or 'unknown'}, Timeframe: {timeframe_hint or 'unknown'}."

    b64 = base64.b64encode(raw_bytes).decode("ascii")

    if provider == "gemini":
        api_key = resolve_provider_key(db, user_id, "gemini", settings.gemini_api_key)
        if not api_key:
            raise ChartScannerError(
                "AI Vision scanner is not configured. Add GEMINI_API_KEY in backend .env or in your server-side API Key Vault. No fake signal was generated.",
                status_code=503,
            )
        parsed = _call_gemini_vision(api_key, settings.gemini_model, meta["mime_type"], b64, VISION_PROMPT + prompt_extra, settings.ai_http_timeout_seconds)
        return parsed, meta, f"gemini:{settings.gemini_model}"

    if provider == "openai":
        api_key = resolve_provider_key(db, user_id, "openai", settings.openai_api_key)
        if not api_key:
            raise ChartScannerError(
                "AI Vision scanner is not configured. Add OPENAI_API_KEY in backend .env or in your server-side API Key Vault. No fake signal was generated.",
                status_code=503,
            )
        parsed = _call_openai_vision(api_key, settings.openai_model, meta["mime_type"], b64, VISION_PROMPT + prompt_extra, settings.ai_http_timeout_seconds)
        return parsed, meta, f"openai:{settings.openai_model}"

    raise ChartScannerError(
        "AI Vision scanner is disabled (AI_PROVIDER=none). Configure gemini or openai in backend .env. No fake signal was generated.",
        status_code=503,
    )


def _call_gemini_vision(api_key: str, model: str, mime: str, b64: str, prompt: str, timeout: float) -> dict[str, Any]:
    url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"
    payload = {
        "contents": [{
            "parts": [
                {"text": prompt},
                {"inline_data": {"mime_type": mime, "data": b64}},
            ]
        }],
        "generationConfig": {"temperature": 0.1, "responseMimeType": "application/json"},
    }
    try:
        with httpx.Client(timeout=timeout) as client:
            resp = client.post(url, params={"key": api_key}, json=payload)
        if resp.status_code != 200:
            raise ChartScannerError(f"Gemini Vision HTTP {resp.status_code}", status_code=502)
        data = resp.json()
        text = data["candidates"][0]["content"]["parts"][0]["text"]
        return _extract_json_object(text)
    except ChartScannerError:
        raise
    except Exception as exc:
        raise ChartScannerError(f"Gemini Vision call failed: {type(exc).__name__}", status_code=502)


def _call_openai_vision(api_key: str, model: str, mime: str, b64: str, prompt: str, timeout: float) -> dict[str, Any]:
    url = "https://api.openai.com/v1/chat/completions"
    payload = {
        "model": model,
        "temperature": 0.1,
        "response_format": {"type": "json_object"},
        "messages": [
            {
                "role": "user",
                "content": [
                    {"type": "text", "text": prompt},
                    {"type": "image_url", "image_url": {"url": f"data:{mime};base64,{b64}"}},
                ],
            }
        ],
    }
    try:
        with httpx.Client(timeout=timeout) as client:
            resp = client.post(url, headers={"Authorization": f"Bearer {api_key}"}, json=payload)
        if resp.status_code != 200:
            raise ChartScannerError(f"OpenAI Vision HTTP {resp.status_code}", status_code=502)
        data = resp.json()
        text = data["choices"][0]["message"]["content"]
        return _extract_json_object(text)
    except ChartScannerError:
        raise
    except Exception as exc:
        raise ChartScannerError(f"OpenAI Vision call failed: {type(exc).__name__}", status_code=502)
