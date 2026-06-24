package com.yumyum.backend.meal.mapper;

import com.yumyum.backend.meal.embedding.FoodEmbeddingRow;
import com.yumyum.backend.meal.embedding.FoodEmbeddingTarget;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FoodEmbeddingMapper {

    // 인덱스 적재용: food_id + 임베딩 JSON 전체 조회.
    List<FoodEmbeddingRow> findAll();

    // 백필 대상: 아직 임베딩이 없는 음식 일부(id 오름차순).
    List<FoodEmbeddingTarget> findFoodsWithoutEmbedding(@Param("limit") int limit);

    // 백필 진행 추적용: 임베딩 없는 음식 개수.
    long countMissing();

    // 임베딩 적재(있으면 갱신). embedding은 JSON 배열 문자열.
    void upsert(@Param("foodId") Long foodId,
                @Param("model") String model,
                @Param("dims") int dims,
                @Param("embedding") String embedding);
}
