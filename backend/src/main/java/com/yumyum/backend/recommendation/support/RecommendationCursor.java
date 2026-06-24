package com.yumyum.backend.recommendation.support;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

// 1페이지에서 결정한 정렬(sort)·조회 모드(fallback)·부족 매크로를 다음 페이지까지 그대로 유지한다.
// 페이지마다 부족 매크로를 재산정하거나 정렬을 바꾸면 keyset pagination이 중간에 깨지기 때문이다.
// sort별 keyset 기준값을 모두 담아 두고(RecipeCursor와 동일), 매퍼가 sort에 맞는 컬럼만 사용한다.
@Getter
@Setter
@NoArgsConstructor
public class RecommendationCursor {

    private String sort;
    private Long id;
    private Integer saveCount;       // popular 기준
    private LocalDateTime createdAt; // latest 기준
    private Integer cookMinutes;     // shortest 기준(NULL 가능 — 마지막 구간)
    private boolean fallback;
    private String macro;            // DeficitMacro enum name
}
