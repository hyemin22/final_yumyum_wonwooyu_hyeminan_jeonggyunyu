package com.yumyum.backend.meal.mapper;

import com.yumyum.backend.meal.domain.MealFoodItem;
import com.yumyum.backend.meal.query.MealFoodName;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MealFoodItemMapper {
    void insert(MealFoodItem item);
    MealFoodItem findById(Long id);
    List<MealFoodItem> findByMealEntryId(Long mealEntryId);
    List<MealFoodName> findNamesByMealEntryIds(@Param("mealEntryIds") List<Long> mealEntryIds);
    void update(MealFoodItem item);
    void delete(Long id);
    void deleteByMealEntryId(Long mealEntryId);
}
