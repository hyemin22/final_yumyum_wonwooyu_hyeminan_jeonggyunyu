package com.yumyum.backend.meal.service;

import com.yumyum.backend.meal.analyzer.EstimatedFoodItem;
import com.yumyum.backend.meal.embedding.EmbeddingClient;
import com.yumyum.backend.meal.embedding.FoodEmbeddingIndex;
import com.yumyum.backend.meal.embedding.FoodMatch;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// 사진 분석으로 추출된 음식명을 food 마스터에 임베딩 유사도로 매칭해 food_id를 찾는다.
// 매칭은 부가 정보(연결)일 뿐 분석 자체를 막아선 안 되므로, 어떤 실패에도 예외를 던지지 않고
// 해당 항목을 null(미매칭)로 둔다. 오연결을 막기 위해 임계값(match-threshold) 이상만 연결한다.
@Slf4j
@Service
public class FoodMatchService {

    private final EmbeddingClient embeddingClient;
    private final FoodEmbeddingIndex foodEmbeddingIndex;
    private final double matchThreshold;

    public FoodMatchService(EmbeddingClient embeddingClient,
                            FoodEmbeddingIndex foodEmbeddingIndex,
                            @Value("${food.embedding.match-threshold}") double matchThreshold) {
        this.embeddingClient = embeddingClient;
        this.foodEmbeddingIndex = foodEmbeddingIndex;
        this.matchThreshold = matchThreshold;
    }

    // items와 같은 크기·순서의 food_id 리스트를 반환한다. 미매칭/실패 자리는 null.
    public List<Long> matchAll(List<EstimatedFoodItem> items) {
        if (items.isEmpty() || !foodEmbeddingIndex.isReady()) {
            return nullList(items.size());
        }

        List<float[]> vectors;
        try {
            vectors = embeddingClient.embed(
                    items.stream().map(EstimatedFoodItem::getName).toList());
        } catch (Exception e) {
            log.warn("사진 분석 음식 매칭용 임베딩 실패, 매칭 생략", e);
            return nullList(items.size());
        }

        List<Long> foodIds = new ArrayList<>(items.size());
        for (float[] vector : vectors) {
            foodIds.add(foodEmbeddingIndex.best(vector, matchThreshold)
                    .map(FoodMatch::foodId)
                    .orElse(null));
        }
        return foodIds;
    }

    private List<Long> nullList(int size) {
        return new ArrayList<>(Collections.nCopies(size, null));
    }
}
