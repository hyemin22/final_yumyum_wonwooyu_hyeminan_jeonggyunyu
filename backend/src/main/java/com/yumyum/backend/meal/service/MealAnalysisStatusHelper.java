package com.yumyum.backend.meal.service;

import com.yumyum.backend.meal.mapper.MealEntryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class MealAnalysisStatusHelper {

    private final MealEntryMapper mealEntryMapper;

    // REQUIRES_NEW: MealAnalysisService.analyze()의 트랜잭션이 롤백되어도
    // failed 상태는 별도로 커밋되어야 함 (자기 자신 호출 시 프록시가 적용되지 않으므로 별도 빈으로 분리)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(Long mealEntryId) {
        mealEntryMapper.updateStatus(mealEntryId, "failed");
    }
}
