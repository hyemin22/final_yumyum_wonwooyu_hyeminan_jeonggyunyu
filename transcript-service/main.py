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

app = FastAPI(title="YouTube Transcript Service")


def extract_video_id(url: str) -> str | None:
    """유튜브 URL에서 video_id를 추출한다."""
    patterns = [
        r"(?:v=|youtu\.be/|/embed/|/shorts/)([A-Za-z0-9_-]{11})",
    ]
    for p in patterns:
        m = re.search(p, url)
        if m:
            return m.group(1)
    return None


def get_metadata(url: str) -> dict:
    """yt-dlp로 제목·썸네일·길이를 가져온다."""
    ydl_opts = {
        "quiet": True,
        "no_warnings": True,
        "skip_download": True,
    }
    with yt_dlp.YoutubeDL(ydl_opts) as ydl:
        info = ydl.extract_info(url, download=False)
        return {
            "title": info.get("title", ""),
            "thumbnail_url": info.get("thumbnail"),
            "duration_sec": info.get("duration"),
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
    return " ".join(entry.text for entry in entries)


@app.get("/extract")
async def extract(url: str = Query(..., description="유튜브 영상 URL")):
    video_id = extract_video_id(url)
    if not video_id:
        return JSONResponse(status_code=422, content={"reason": "invalid_url"})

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
        meta = get_metadata(url)
    except Exception as e:
        # 메타 실패는 자막이 있으면 빈 값으로 허용
        meta = {"title": "", "thumbnail_url": None, "duration_sec": None}

    return {
        "title": meta["title"],
        "thumbnail_url": meta["thumbnail_url"],
        "duration_sec": meta["duration_sec"],
        "transcript": transcript_text,
    }


@app.get("/health")
async def health():
    return {"status": "ok"}
