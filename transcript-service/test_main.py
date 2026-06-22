from main import extract_video_id


# 허용된 유튜브 호스트의 정상 URL은 video_id를 추출한다
def test_extract_video_id_valid_watch_url():
    assert extract_video_id("https://www.youtube.com/watch?v=dQw4w9WgXcQ") == "dQw4w9WgXcQ"


def test_extract_video_id_valid_short_domain():
    assert extract_video_id("https://youtu.be/dQw4w9WgXcQ") == "dQw4w9WgXcQ"


def test_extract_video_id_valid_mobile_host():
    assert extract_video_id("https://m.youtube.com/watch?v=dQw4w9WgXcQ") == "dQw4w9WgXcQ"


def test_extract_video_id_valid_shorts():
    assert extract_video_id("https://www.youtube.com/shorts/dQw4w9WgXcQ") == "dQw4w9WgXcQ"


# SSRF 방지: 허용되지 않은 호스트는 패턴이 맞아도 거부한다
def test_extract_video_id_rejects_unknown_host_with_matching_pattern():
    assert extract_video_id("https://evil.example.com/embed/aaaaaaaaaaa") is None


def test_extract_video_id_rejects_internal_ip_with_matching_pattern():
    assert extract_video_id("https://169.254.169.254/v=aaaaaaaaaaa") is None


def test_extract_video_id_rejects_lookalike_subdomain():
    # youtube.com.evil.com 같은 호스트 위장 — urlparse 기준 hostname은 evil.com이 아니라
    # "youtube.com.evil.com" 전체이므로 allow-list에 없어 거부된다
    assert extract_video_id("https://youtube.com.evil.com/watch?v=aaaaaaaaaaa") is None


# SSRF 방지: scheme이 https가 아니면 거부한다 (http·file 등)
def test_extract_video_id_rejects_non_https_scheme():
    assert extract_video_id("http://www.youtube.com/watch?v=dQw4w9WgXcQ") is None
    assert extract_video_id("file:///etc/passwd") is None


def test_extract_video_id_rejects_no_pattern_match():
    assert extract_video_id("https://www.youtube.com/") is None
