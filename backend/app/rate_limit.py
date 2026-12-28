"""Thread-safe sliding-window rate limiter middleware/dependency."""

from __future__ import annotations

import threading
import time
from collections import defaultdict, deque

from fastapi import HTTPException, Request, status


class SlidingWindowRateLimiter:
    def __init__(self) -> None:
        self._lock = threading.Lock()
        self._hits: dict[str, deque[float]] = defaultdict(deque)

    def check(self, key: str, limit: int, window_seconds: int = 60) -> tuple[bool, int]:
        now = time.monotonic()
        cutoff = now - window_seconds
        with self._lock:
            q = self._hits[key]
            while q and q[0] <= cutoff:
                q.popleft()
            if len(q) >= limit:
                retry_after = max(1, int(window_seconds - (now - q[0])))
                return False, retry_after
            q.append(now)
            return True, 0

    def reset(self) -> None:
        with self._lock:
            self._hits.clear()


limiter = SlidingWindowRateLimiter()


def client_identifier(request: Request, scope: str = "global") -> str:
    forwarded = request.headers.get("x-forwarded-for", "")
    ip = forwarded.split(",")[0].strip() if forwarded else (request.client.host if request.client else "unknown")
    auth_header = request.headers.get("authorization", "")
    token_part = auth_header[-16:] if len(auth_header) > 16 else ""
    return f"{scope}:{ip}:{token_part}"


def enforce_rate_limit(request: Request, scope: str, limit: int, window_seconds: int = 60) -> None:
    allowed, retry_after = limiter.check(client_identifier(request, scope), limit, window_seconds)
    if not allowed:
        raise HTTPException(
            status_code=status.HTTP_429_TOO_MANY_REQUESTS,
            detail=f"Rate limit exceeded for {scope}. Retry in {retry_after}s.",
            headers={"Retry-After": str(retry_after)},
        )
