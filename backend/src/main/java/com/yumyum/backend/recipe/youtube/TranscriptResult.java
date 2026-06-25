package com.yumyum.backend.recipe.youtube;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 파이썬 transcript-service의 GET /extract 성공 응답.
 * transcript가 없거나 빈 문자열이면 자막 없음으로 처리한다.
 */
@Getter
@Setter
@NoArgsConstructor
public class TranscriptResult {

    private String title;

    @JsonProperty("thumbnail_url")
    private String thumbnailUrl;

    @JsonProperty("duration_sec")
    private Integer durationSec;

    /** 유튜브 자동자막 전문. 자막 없으면 null 또는 빈 문자열. */
    private String transcript;

    /** 유튜브 챕터 리스트. 없으면 빈 리스트. */
    private java.util.List<TranscriptChapter> chapters = new java.util.ArrayList<>();
}
