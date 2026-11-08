"""Polite, cached, strictly sequential HTTP fetching."""
import random
import time
import urllib.error
import urllib.request
from pathlib import Path

USER_AGENT = (
    "Apolytikia-personal-scraper/1.0 (one-off dataset for a personal offline Android app; "
    "sequential requests, 1-2 s apart, pages cached locally)"
)


class FetchError(Exception):
    pass


class Fetcher:
    def __init__(self, cache_dir, offline=False, min_delay=1.0, max_delay=2.0, retries=3):
        self.cache_dir = Path(cache_dir)
        self.offline = offline
        self.min_delay = min_delay
        self.max_delay = max_delay
        self.retries = retries
        self._last_request = 0.0
        self.network_requests = 0

    def _wait(self):
        delay = random.uniform(self.min_delay, self.max_delay)
        remaining = self._last_request + delay - time.monotonic()
        if remaining > 0:
            time.sleep(remaining)

    def _download(self, url):
        request = urllib.request.Request(
            url, headers={"User-Agent": USER_AGENT, "Accept-Language": "el"}
        )
        for attempt in range(1, self.retries + 1):
            self._wait()
            self._last_request = time.monotonic()
            self.network_requests += 1
            try:
                with urllib.request.urlopen(request, timeout=15) as response:
                    final_url = response.geturl()
                    charset = response.headers.get_content_charset() or "utf-8"
                    body = response.read()
                if final_url != url:
                    raise FetchError(f"{url} redirected to {final_url}")
                return body.decode(charset)
            except (urllib.error.URLError, TimeoutError, ConnectionError) as e:
                if attempt == self.retries:
                    raise FetchError(f"{url}: {e}") from e
                print(f"  retry {attempt}/{self.retries - 1} in {5 * attempt} s: {url}: {e}", flush=True)
                time.sleep(5 * attempt)

    def get(self, url, cache_name, validate=None):
        """Return the page, from cache if present. validate(html) may raise to refuse caching."""
        path = self.cache_dir / cache_name
        if path.exists():
            return path.read_text(encoding="utf-8")
        if self.offline:
            raise FetchError(f"not cached and offline: {cache_name}")
        html = self._download(url)
        if validate is not None:
            validate(html)
        path.parent.mkdir(parents=True, exist_ok=True)
        tmp = path.with_suffix(".tmp")
        tmp.write_text(html, encoding="utf-8")
        tmp.replace(path)
        return html
