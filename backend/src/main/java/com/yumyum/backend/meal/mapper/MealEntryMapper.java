package com.yumyum.backend.meal.mapper;

import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.query.MealPhotoListQuery;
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

    // 분석완료(done)·사진 있는 끼니를 최신순(eaten_at DESC)·커서 조건으로 조회한다(내 사진 갤러리).
    List<MealEntry> findPhotosByUser(MealPhotoListQuery query);

    // 분석완료·사진 있는 끼니의 총 개수를 조회한다.
    long countPhotosByUser(@Param("userId") Long userId);
    void updateStatus(@Param("id") Long id, @Param("status") String status);
    void updateAnalysisResult(MealEntry mealEntry);
    void updateFields(MealEntry mealEntry);
    void delete(Long id);
}
