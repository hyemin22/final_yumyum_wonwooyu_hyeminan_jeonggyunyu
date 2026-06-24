package com.yumyum.backend.meal.service;

import com.yumyum.backend.meal.domain.Food;
import com.yumyum.backend.meal.dto.FoodResponse;
import com.yumyum.backend.meal.dto.FoodSearchResponse;
import com.yumyum.backend.meal.embedding.EmbeddingClient;
import com.yumyum.backend.meal.embedding.FoodEmbeddingIndex;
import com.yumyum.backend.meal.embedding.FoodMatch;
import com.yumyum.backend.meal.mapper.FoodMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// 음식 검색: prefix 정확 매칭 → 부분일치(중간어) → 시맨틱(임베딩) 순으로 채운다.
// prefix(name LIKE 'q%')는 정확·저렴하므로 우선하고, "분류_메뉴명" 형식 때문에 질의어가 이름
// 중간에 오는 경우(예: "매콤")는 부분일치(LIKE '%q%')로 잡는다. 리터럴 일치는 임베딩 랭킹이
// 약한 짧은 질의에서도 항상 신뢰할 수 있으므로 시맨틱보다 먼저 채운다. 시맨틱은 그래도 남는
// 슬롯만 보충하며, 관련도 랭킹이라 커서 페이징과 맞지 않아 단일 페이지로 반환한다.
@Slf4j
@Service
@Transactional(readOnly = true)
public class FoodService {

    private final FoodMapper foodMapper;
    private final EmbeddingClient embeddingClient;
    private final FoodEmbeddingIndex foodEmbeddingIndex;
    private final double searchMinScore;

    public FoodService(FoodMapper foodMapper,
                       EmbeddingClient embeddingClient,
                       FoodEmbeddingIndex foodEmbeddingIndex,
                       @Value("${food.embedding.search-min-score}") double searchMinScore) {
        this.foodMapper = foodMapper;
        this.embeddingClient = embeddingClient;
        this.foodEmbeddingIndex = foodEmbeddingIndex;
        this.searchMinScore = searchMinScore;
    }

    // cursor는 하위 호환을 위해 시그니처에 남겨두지만, 시맨틱 랭킹은 단일 페이지라 사용하지 않는다(next_cursor는 항상 null).
    public FoodSearchResponse search(String q, Long cursor, int limit) {
        // 1) prefix 정확 매칭 (정확·저렴)
        Map<Long, Food> ranked = new LinkedHashMap<>();
        for (Food food : foodMapper.search(q, null, limit)) {
            ranked.put(food.getId(), food);
        }

        // 2) 한 페이지를 못 채웠으면 부분일치(LIKE '%q%')로 보충 — 시맨틱보다 먼저, 리터럴 일치 우선
        if (ranked.size() < limit) {
            int need = limit - ranked.size();
            for (Food food : foodMapper.searchContains(q, new ArrayList<>(ranked.keySet()), need)) {
                ranked.putIfAbsent(food.getId(), food);
            }
        }

        // 3) 그래도 못 채웠고 인덱스가 준비됐으면 시맨틱으로 보충
        if (ranked.size() < limit && foodEmbeddingIndex.isReady()) {
            for (Food food : semanticFill(q, ranked.keySet(), limit - ranked.size())) {
                ranked.putIfAbsent(food.getId(), food);
            }
        }

        List<FoodResponse> foods = ranked.values().stream()
                .limit(limit)
                .map(FoodResponse::new)
                .toList();
        return new FoodSearchResponse(foods, null);
    }

    // 임베딩 유사도로 need개를 보충한다. 이미 prefix로 잡힌 id(exclude)는 제외하고 점수순으로 정렬해 반환한다.
    private List<Food> semanticFill(String q, java.util.Set<Long> exclude, int need) {
        float[] queryVector;
        try {
            queryVector = embeddingClient.embed(q);
        } catch (Exception e) {
            // 임베딩 호출 실패는 검색 전체를 막지 않는다 — prefix 결과만으로 응답한다.
            log.warn("음식 시맨틱 검색 임베딩 실패, prefix 결과만 반환: q={}", q, e);
            return List.of();
        }

        // exclude와 겹쳐 버려질 후보를 감안해 넉넉히 뽑은 뒤 need개로 자른다.
        List<FoodMatch> matches =
                foodEmbeddingIndex.search(queryVector, need + exclude.size() + need, searchMinScore);

        List<Long> ids = matches.stream()
                .map(FoodMatch::foodId)
                .filter(id -> !exclude.contains(id))
                .limit(need)
                .toList();
        if (ids.isEmpty()) {
            return List.of();
        }

        // findByIds는 순서를 보장하지 않으므로 매칭 점수 순서(ids 순서)대로 재정렬한다.
        Map<Long, Food> byId = new java.util.HashMap<>();
        for (Food food : foodMapper.findByIds(ids)) {
            byId.put(food.getId(), food);
        }
        return ids.stream().map(byId::get).filter(java.util.Objects::nonNull).toList();
    }
}
