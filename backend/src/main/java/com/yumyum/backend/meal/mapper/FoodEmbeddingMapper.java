package com.yumyum.backend.meal.mapper;

import com.yumyum.backend.meal.embedding.FoodEmbeddingRow;
import com.yumyum.backend.meal.embedding.FoodEmbeddingTarget;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FoodEmbeddingMapper {

    // 인덱스 전체 개수 조회.
    int countAll();

    // 인덱스 차원 수 조회.
    Integer getDimensions();

    // OOM 방지를 위한 Streaming Fetch.
    void fetchStream(org.apache.ibatis.session.ResultHandler<FoodEmbeddingRow> handler);

    // 백필 대상: 아직 임베딩이 없는 음식 일부(id 오름차순).
    List<FoodEmbeddingTarget> findFoodsWithoutEmbedding(@Param("limit") int limit);

    // 백필 진행 추적용: 임베딩 없는 음식 개수.
    long countMissing();

    // 임베딩 적재(있으면 갱신). embedding은 JSON 배열 문자열.
    void upsert(@Param("foodId") Long foodId,
                @Param("model") String model,
                @Param("dims") int dims,
                @Param("embedding") String embedding);

    // 전체 재생성(모델·차원 변경) 전처리: food_embedding 전행 삭제.
    void deleteAll();
}
