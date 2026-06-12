package com.yumyum.backend.meal.mapper;

import com.yumyum.backend.meal.domain.MealEntry;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface MealEntryMapper {
    void insert(MealEntry mealEntry);
    MealEntry findById(Long id);
    List<MealEntry> findByUserAndDateRange(@Param("userId") Long userId,
                                            @Param("start") LocalDateTime start,
                                            @Param("end") LocalDateTime end);
    void updateStatus(@Param("id") Long id, @Param("status") String status);
    void updateAnalysisResult(MealEntry mealEntry);
    void updateFields(MealEntry mealEntry);
    void delete(Long id);
}
