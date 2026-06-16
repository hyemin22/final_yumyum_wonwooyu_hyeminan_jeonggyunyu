package com.yumyum.backend.recipe.youtube;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * 파이썬 transcript-service에 자막을 요청하는 HTTP 클라이언트.
 *
 * 계약:
 *   GET {base-url}/extract?url=<youtube_url>
 *   200 → {title, thumbnail_url, duration_sec, transcript}
 *   422 → {reason: "no_captions"} (자막 없음)
 *   502 → 파이썬 내부 오류
 *
 * KakaoClient 패턴을 그대로 따른다.
 */
@Slf4j
@Component
public class TranscriptClient {

    private final RestClient restClient;

    public TranscriptClient(
            @Value("${transcript.base-url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        // 자막 추출은 최대 30초까지 기다린다 (영상 길이에 따라 느릴 수 있음)
        factory.setReadTimeout(30_000);

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    /**
     * 유튜브 영상 URL에서 자막과 메타데이터를 가져온다.
     *
     * @throws NoCaptionsException 자막이 없는 영상인 경우 (파이썬 422 응답)
     * @throws TranscriptFetchException 파이썬 서비스 오류 또는 네트워크 문제
     */
    public TranscriptResult extract(String youtubeUrl) {
        try {
            return restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/extract")
                            .queryParam("url", youtubeUrl)
                            .build())
                    .retrieve()
                    .body(TranscriptResult.class);
        } catch (HttpClientErrorException.UnprocessableEntity e) {
            // 422: 자막 없음
            log.info("자막 없는 영상: url={}", youtubeUrl);
            throw new NoCaptionsException(youtubeUrl);
        } catch (Exception e) {
            log.error("transcript 서비스 호출 실패: url={}", youtubeUrl, e);
            throw new TranscriptFetchException("transcript 서비스 오류", e);
        }
    }

    /** 자막을 찾을 수 없는 영상임을 나타내는 예외. */
    public static class NoCaptionsException extends RuntimeException {
        public NoCaptionsException(String url) {
            super("자막 없는 영상: " + url);
        }
    }

    /** transcript-service 호출 자체의 오류를 나타내는 예외. */
    public static class TranscriptFetchException extends RuntimeException {
        public TranscriptFetchException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
