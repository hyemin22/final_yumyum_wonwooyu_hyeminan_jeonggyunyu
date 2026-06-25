"""
YouTube transcript-service
- GET /extract?url=<youtube_url>
  200: {title, thumbnail_url, duration_sec, transcript}
  422: {reason: "no_captions"}  (자막 없음 / 비공개 / 봇차단)
  502: {detail: "..."}           (파이썬 내부 오류)
"""

from fastapi import FastAPI, Query
from fastapi.responses import JSONResponse
import yt_dlp
from youtube_transcript_api import YouTubeTranscriptApi
from youtube_transcript_api._errors import (
    NoTranscriptFound,
    TranscriptsDisabled,
    VideoUnavailable,
)
import re
from urllib.parse import urlparse

app = FastAPI(title="YouTube Transcript Service")

ALLOWED_HOSTS = {"youtube.com", "www.youtube.com", "m.youtube.com", "youtu.be"}


def extract_video_id(url: str) -> str | None:
    """유튜브 URL을 검증하고 video_id를 추출한다.

    SSRF 방지: https + 허용된 유튜브 호스트가 아니면 거부한다.
    이 검증을 통과하지 못하면 yt-dlp/자막 조회 어디에도 원본 url을 넘기지 않는다.
    """
    try:
        parsed = urlparse(url)
    except ValueError:
        return None

    if parsed.scheme != "https" or parsed.hostname not in ALLOWED_HOSTS:
        return None

    patterns = [
        r"(?:v=|youtu\.be/|/embed/|/shorts/)([A-Za-z0-9_-]{11})",
    ]
    for p in patterns:
        m = re.search(p, url)
        if m:
            return m.group(1)
    return None


def get_metadata(url: str) -> dict:
    """yt-dlp로 제목·썸네일·길이·챕터를 가져온다."""
    ydl_opts = {
        "quiet": True,
        "no_warnings": True,
        "skip_download": True,
    }
    with yt_dlp.YoutubeDL(ydl_opts) as ydl:
        info = ydl.extract_info(url, download=False)
        chapters = []
        if info.get("chapters"):
            for c in info["chapters"]:
                chapters.append({
                    "start_sec": int(c.get("start_time", 0)),
                    "end_sec": int(c.get("end_time", 0)),
                    "title": c.get("title", "")
                })
        return {
            "title": info.get("title", ""),
            "thumbnail_url": info.get("thumbnail"),
            "duration_sec": info.get("duration"),
            "chapters": chapters,
        }


def get_transcript(video_id: str) -> str:
    """youtube-transcript-api로 자동자막을 가져와 하나의 문자열로 합친다.

    한국어 자막을 우선으로 시도하고, 없으면 첫 번째 자막을 사용한다.
    """
    transcript_list = YouTubeTranscriptApi.list_transcripts(video_id)

    # 한국어 자동자막 우선, 없으면 첫 번째 자동자막
    try:
        transcript = transcript_list.find_generated_transcript(["ko", "en"])
    except NoTranscriptFound:
        # 수동 자막이라도 시도
        transcript = next(iter(transcript_list))

    entries = transcript.fetch()
    
    # AI가 챕터를 유추할 수 있도록 각 자막 줄 앞에 [N초] 형태로 타임스탬프를 붙인다.
    lines = []
    for entry in entries:
        start_sec = int(entry["start"])
        lines.append(f"[{start_sec}초] {entry['text']}")
    
    return " ".join(lines)


@app.get("/extract")
def extract(url: str = Query(..., description="유튜브 영상 URL")):
    # def(동기) 핸들러 — FastAPI가 스레드풀에서 실행해, 이 안의 yt_dlp/자막 조회
    # 블로킹 호출이 asyncio 이벤트 루프(다른 요청·/health)를 막지 않게 한다.
    video_id = extract_video_id(url)
    if not video_id:
        return JSONResponse(status_code=422, content={"reason": "invalid_url"})

    # SSRF 방지: 이후 모든 외부 요청(yt-dlp)은 검증된 video_id로 재구성한
    # 정규화 URL만 사용한다 — 사용자가 보낸 원본 url 문자열은 더 이상 쓰지 않는다.
    canonical_url = f"https://www.youtube.com/watch?v={video_id}"

    try:
        transcript_text = get_transcript(video_id)
    except (NoTranscriptFound, TranscriptsDisabled):
        return JSONResponse(status_code=422, content={"reason": "no_captions"})
    except VideoUnavailable:
        return JSONResponse(status_code=422, content={"reason": "video_unavailable"})
    except Exception as e:
        # 봇차단(IP 블록) 포함 — 502로 반환
        return JSONResponse(status_code=502, content={"detail": str(e)})

    try:
        meta = get_metadata(canonical_url)
    except Exception as e:
        # 메타 실패는 자막이 있으면 빈 값으로 허용
        meta = {"title": "", "thumbnail_url": None, "duration_sec": None, "chapters": []}

    return {
        "title": meta["title"],
        "thumbnail_url": meta["thumbnail_url"],
        "duration_sec": meta["duration_sec"],
        "transcript": transcript_text,
        "chapters": meta["chapters"],
    }


@app.get("/health")
async def health():
    return {"status": "ok"}


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=8000)
