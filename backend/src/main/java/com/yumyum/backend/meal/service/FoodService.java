package com.yumyum.backend.meal.service;

import com.yumyum.backend.meal.domain.Food;
import com.yumyum.backend.meal.dto.FoodResponse;
import com.yumyum.backend.meal.dto.FoodSearchResponse;
import com.yumyum.backend.meal.mapper.FoodMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FoodService {

    private final FoodMapper foodMapper;

    public FoodSearchResponse search(String q, Long cursor, int limit) {
        List<Food> foods = foodMapper.search(q, cursor, limit + 1);

        boolean hasNext = foods.size() > limit;
        List<Food> page = hasNext ? foods.subList(0, limit) : foods;
        String nextCursor = hasNext ? String.valueOf(page.get(page.size() - 1).getId()) : null;

        return new FoodSearchResponse(page.stream().map(FoodResponse::new).toList(), nextCursor);
    }
}
