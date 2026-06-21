package com.yumyum.backend.recommendation.ai;

import com.yumyum.backend.statistics.domain.DailySummary;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

// GMS에게 인사이트 생성을 요청할 때 필요한 입력 — 지난 7일 일간 통계와 오늘 부족 매크로 키워드.
@Getter
@RequiredArgsConstructor
public class InsightContext {

    private final List<DailySummary> last7Days;

    // 오늘 부족 매크로에서 도출한 키워드. 목표 미설정 등으로 산출 불가하면 null.
    private final String deficitKeyword;
}
