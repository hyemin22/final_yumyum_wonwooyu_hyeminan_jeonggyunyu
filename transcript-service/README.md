# transcript-service

유튜브 영상 URL에서 자동자막과 메타데이터를 추출하는 FastAPI 게이트웨이.

## 필요 환경

- Python 3.11+
- (권장) 로컬/residential IP — 클라우드 IP는 youtube-transcript-api 봇차단 대상

## 실행 방법

```bash
cd transcript-service
python -m venv .venv
# Windows
.venv\Scripts\activate
# Mac/Linux
source .venv/bin/activate

pip install -r requirements.txt
uvicorn main:app --reload --port 8000
```

## API

### GET /extract?url=\<youtube_url\>

유튜브 영상에서 자막과 메타데이터를 추출한다.

**성공 (200)**
```json
{
  "title": "된장찌개 황금레시피",
  "thumbnail_url": "https://...",
  "duration_sec": 620,
  "transcript": "오늘은 된장찌개를 만들어볼게요..."
}
```

**자막 없음 (422)**
```json
{ "reason": "no_captions" }
```
- 이 경우 Java 쪽 import status가 `failed`로 전환된다.

**서비스 오류 (502)**
```json
{ "detail": "..." }
```

### GET /health

서비스 상태 확인.

## 주의

- `youtube-transcript-api`는 비공식 라이브러리로, **클라우드/데이터센터 IP**에서 실행하면 봇차단을 받을 수 있다.
- 데모 환경에서는 반드시 **로컬 또는 residential IP**에서 실행한다.
- 한국어 자동자막 우선 → 영어 자동자막 → 첫 번째 자막 순으로 시도한다.
- 수동으로 작성된 자막은 quality가 높지만 희소하다.
