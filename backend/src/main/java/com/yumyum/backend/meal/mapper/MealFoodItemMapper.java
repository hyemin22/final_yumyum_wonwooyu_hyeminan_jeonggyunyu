package com.yumyum.backend.meal.mapper;

import com.yumyum.backend.meal.domain.MealFoodItem;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface MealFoodItemMapper {
    void insert(MealFoodItem item);
    MealFoodItem findById(Long id);
    List<MealFoodItem> findByMealEntryId(Long mealEntryId);
    void update(MealFoodItem item);
    void delete(Long id);
    void deleteByMealEntryId(Long mealEntryId);
}
