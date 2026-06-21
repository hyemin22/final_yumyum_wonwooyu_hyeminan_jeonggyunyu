package com.yumyum.backend.recommendation.mapper;

import com.yumyum.backend.recommendation.domain.Insight;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface InsightMapper {

    // 사용자의 특정 범위(scope) 인사이트 캐시를 조회한다.
    Insight findByUserAndScope(
            @Param("userId") Long userId,
            @Param("scope") String scope);

    // 인사이트 캐시를 생성하거나 기존 값을 갱신한다.
    void upsert(Insight insight);
}
