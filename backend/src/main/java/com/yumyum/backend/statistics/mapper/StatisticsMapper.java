package com.yumyum.backend.statistics.mapper;

import com.yumyum.backend.statistics.domain.DailySummary;
import com.yumyum.backend.statistics.query.MealTimeAggregate;
import com.yumyum.backend.statistics.query.NutritionAggregate;
import com.yumyum.backend.statistics.query.TopFoodAggregate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface StatisticsMapper {

    // 지정 날짜의 분석 완료 식사를 합산한다.
    NutritionAggregate aggregateDailyMeals(
            @Param("userId") Long userId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    // 사용자의 분석 완료 식사가 있는 날짜를 조회한다.
    List<LocalDate> findDoneMealDates(@Param("userId") Long userId);

    // 일간 통계를 생성하거나 기존 값을 갱신한다.
    void upsertDailySummary(DailySummary summary);

    // 식사 기록이 사라진 날짜의 일간 통계를 삭제한다.
    void deleteDailySummary(
            @Param("userId") Long userId,
            @Param("day") LocalDate day);

    // 사용자의 지정 날짜 일간 통계를 조회한다.
    DailySummary findDailySummary(
            @Param("userId") Long userId,
            @Param("day") LocalDate day);

    // 지정 기간의 일간 통계를 날짜순으로 조회한다.
    List<DailySummary> findDailySummaries(
            @Param("userId") Long userId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);

    // 요청 기간에 가장 자주 먹은 음식 다섯 개를 조회한다.
    List<TopFoodAggregate> findTopFoods(
            @Param("userId") Long userId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    // 요청 기간의 아침·점심·저녁 평균 식사 시각을 조회한다.
    List<MealTimeAggregate> aggregateMealTimes(
            @Param("userId") Long userId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);
}
