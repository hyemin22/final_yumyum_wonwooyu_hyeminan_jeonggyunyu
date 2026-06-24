package com.yumyum.backend.statistics.service;

import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.auth.mapper.UserMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.statistics.domain.DailySummary;
import com.yumyum.backend.statistics.dto.DailySummaryResponse;
import com.yumyum.backend.statistics.dto.MealTimeItemResponse;
import com.yumyum.backend.statistics.dto.MealTimesResponse;
import com.yumyum.backend.statistics.dto.MonthlySummaryResponse;
import com.yumyum.backend.statistics.dto.MonthlyTrendResponse;
import com.yumyum.backend.statistics.dto.NutritionResponse;
import com.yumyum.backend.statistics.dto.TopFoodItemResponse;
import com.yumyum.backend.statistics.dto.TopFoodsResponse;
import com.yumyum.backend.statistics.dto.WeeklySummaryResponse;
import com.yumyum.backend.statistics.mapper.StatisticsMapper;
import com.yumyum.backend.statistics.query.MealTimeAggregate;
import com.yumyum.backend.statistics.query.TopFoodAggregate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatisticsQueryService {

    private static final int TREND_MONTH_COUNT = 6;
    private static final int MIN_YEAR = 1900;
    private static final int MAX_YEAR = 2100;
    private static final List<String> MEAL_TIME_SLOTS =
            List.of("breakfast", "lunch", "dinner");

    private final StatisticsMapper statisticsMapper;
    private final UserMapper userMapper;

    // 지정 날짜의 일간 통계를 조회하고 미기록 날짜는 0으로 채운다.
    public DailySummaryResponse getDailySummary(
            Long userId,
            LocalDate date) {
        User user = findUser(userId);
        DailySummary summary =
                statisticsMapper.findDailySummary(userId, date);
        return DailySummaryResponse.from(date, summary, user);
    }

    // 월요일부터 일요일까지의 주간 합계와 일별 통계를 조회한다.
    public WeeklySummaryResponse getWeeklySummary(
            Long userId,
            LocalDate weekStart) {
        validateWeekStart(weekStart);

        User user = findUser(userId);
        List<DailySummary> summaries =
                statisticsMapper.findDailySummaries(
                        userId,
                        weekStart,
                        weekStart.plusDays(7));
        Map<LocalDate, DailySummary> summariesByDay =
                mapDailySummaries(summaries);
        SummaryTotal total = sumDailySummaries(summaries);

        List<DailySummaryResponse> days = LongStream.range(0, 7)
                .mapToObj(weekStart::plusDays)
                .map(day -> DailySummaryResponse.from(
                        day,
                        summariesByDay.get(day),
                        user))
                .toList();

        return new WeeklySummaryResponse(
                weekStart,
                weekStart.plusDays(6),
                createNutrition(total, user),
                total.balanceScore(),
                days);
    }

    // 지정 월의 합계·평균·달력과 요청 월을 포함한 6개월 추이를 조회한다.
    public MonthlySummaryResponse getMonthlySummary(
            Long userId,
            int year,
            int month) {
        validateYear(year);
        validateMonth(month);

        User user = findUser(userId);
        YearMonth requestedMonth = YearMonth.of(year, month);
        LocalDate monthStart = requestedMonth.atDay(1);
        LocalDate monthEnd = requestedMonth.plusMonths(1).atDay(1);
        List<DailySummary> dailySummaries =
                statisticsMapper.findDailySummaries(
                        userId, monthStart, monthEnd);
        int recordedDays = dailySummaries.size();
        SummaryTotal total = sumDailySummaries(dailySummaries);

        return new MonthlySummaryResponse(
                year,
                month,
                recordedDays,
                createNutrition(total, user),
                createAverageNutrition(total, recordedDays, user),
                total.balanceScore(),
                createCalendar(requestedMonth, dailySummaries, user),
                createTrends(userId, requestedMonth, user));
    }

    // 요청 월에 가장 자주 먹은 음식 다섯 개를 조회한다.
    public TopFoodsResponse getTopFoods(
            Long userId,
            int year,
            int month) {
        validateYear(year);
        validateMonth(month);
        findUser(userId);

        YearMonth yearMonth = YearMonth.of(year, month);
        List<TopFoodAggregate> aggregates =
                statisticsMapper.findTopFoods(
                        userId,
                        yearMonth.atDay(1).atStartOfDay(),
                        yearMonth.plusMonths(1)
                                .atDay(1).atStartOfDay());

        List<TopFoodItemResponse> items =
                IntStream.range(0, aggregates.size())
                        .mapToObj(index -> new TopFoodItemResponse(
                                index + 1,
                                aggregates.get(index)))
                        .toList();

        return new TopFoodsResponse(year, month, items);
    }

    // 요청 월의 아침·점심·저녁 평균 식사 시각을 조회한다.
    public MealTimesResponse getMealTimes(
            Long userId,
            int year,
            int month) {
        validateYear(year);
        validateMonth(month);
        findUser(userId);

        YearMonth yearMonth = YearMonth.of(year, month);
        Map<String, MealTimeAggregate> aggregatesBySlot =
                statisticsMapper.aggregateMealTimes(
                                userId,
                                yearMonth.atDay(1).atStartOfDay(),
                                yearMonth.plusMonths(1)
                                        .atDay(1).atStartOfDay())
                        .stream()
                        .collect(Collectors.toMap(
                                MealTimeAggregate::getSlot,
                                Function.identity()));

        List<MealTimeItemResponse> items = MEAL_TIME_SLOTS.stream()
                .map(slot -> createMealTimeResponse(
                        slot, aggregatesBySlot.get(slot)))
                .toList();

        return new MealTimesResponse(year, month, items);
    }

    // 일간 통계 목록을 날짜 기준 조회 맵으로 변환한다.
    private Map<LocalDate, DailySummary> mapDailySummaries(
            List<DailySummary> summaries) {
        return summaries.stream()
                .collect(Collectors.toMap(
                        DailySummary::getDay,
                        Function.identity()));
    }

    // 일간 통계 목록에서 파생한 합계를 영양 응답으로 변환한다.
    private NutritionResponse createNutrition(
            SummaryTotal total,
            User user) {
        return new NutritionResponse(
                total.kcalTotal(),
                total.carbG(),
                total.proteinG(),
                total.fatG(),
                user);
    }

    // 월간 합계를 기록일 수로 나눈 일평균 영양 응답을 생성한다.
    private NutritionResponse createAverageNutrition(
            SummaryTotal total,
            int recordedDays,
            User user) {
        if (recordedDays == 0) {
            return new NutritionResponse(0, 0, 0, 0, user);
        }
        return new NutritionResponse(
                Math.round((float) total.kcalTotal() / recordedDays),
                total.carbG() / recordedDays,
                total.proteinG() / recordedDays,
                total.fatG() / recordedDays,
                user);
    }

    // 요청 월의 모든 날짜를 포함하는 달력 응답을 생성한다.
    private List<DailySummaryResponse> createCalendar(
            YearMonth yearMonth,
            List<DailySummary> summaries,
            User user) {
        Map<LocalDate, DailySummary> summariesByDay =
                mapDailySummaries(summaries);
        LocalDate monthStart = yearMonth.atDay(1);

        return LongStream.range(0, yearMonth.lengthOfMonth())
                .mapToObj(monthStart::plusDays)
                .map(day -> DailySummaryResponse.from(
                        day,
                        summariesByDay.get(day),
                        user))
                .toList();
    }

    // 요청 월을 포함한 이전 6개월의 일평균 열량과 균형 점수 추이를 생성한다.
    private List<MonthlyTrendResponse> createTrends(
            Long userId,
            YearMonth requestedMonth,
            User user) {
        YearMonth startMonth =
                requestedMonth.minusMonths(TREND_MONTH_COUNT - 1L);
        List<DailySummary> dailySummaries =
                statisticsMapper.findDailySummaries(
                        userId,
                        startMonth.atDay(1),
                        requestedMonth.plusMonths(1).atDay(1));
        Map<YearMonth, List<DailySummary>> summariesByMonth =
                dailySummaries.stream()
                        .collect(Collectors.groupingBy(
                                summary -> YearMonth.from(summary.getDay())));

        return LongStream.range(0, TREND_MONTH_COUNT)
                .mapToObj(startMonth::plusMonths)
                .map(month -> createTrend(
                        month,
                        summariesByMonth.getOrDefault(
                                month, List.of()),
                        user))
                .toList();
    }

    // 한 달의 일간 통계 목록을 6개월 추이 항목으로 변환한다.
    private MonthlyTrendResponse createTrend(
            YearMonth yearMonth,
            List<DailySummary> summaries,
            User user) {
        int recordedDays = summaries.size();
        SummaryTotal total = sumDailySummaries(summaries);
        Integer kcalAchievementRate =
                createKcalAchievementRate(
                        total.kcalTotal(),
                        recordedDays,
                        user);
        return new MonthlyTrendResponse(
                yearMonth.getYear(),
                yearMonth.getMonthValue(),
                kcalAchievementRate,
                total.balanceScore());
    }

    private Integer createKcalAchievementRate(
            int kcalTotal,
            int recordedDays,
            User user) {
        if (recordedDays == 0
                || user.getTargetKcal() == null
                || user.getTargetKcal() <= 0) {
            return null;
        }

        float averageKcal = (float) kcalTotal / recordedDays;
        return Math.round(averageKcal * 100 / user.getTargetKcal());
    }

    // 평균 분을 24시간 형식의 시각으로 변환하고 빈 유형을 보정한다.
    private MealTimeItemResponse createMealTimeResponse(
            String slot,
            MealTimeAggregate aggregate) {
        if (aggregate == null) {
            return new MealTimeItemResponse(slot, null, 0);
        }

        int minute = Math.floorMod(
                aggregate.getAverageMinute(), 24 * 60);
        LocalTime averageTime = LocalTime.of(
                minute / 60,
                minute % 60);

        return new MealTimeItemResponse(
                slot,
                averageTime,
                aggregate.getMealCount());
    }

    // 일간 통계 목록을 합산하고 계산 가능한 점수만 평균낸다.
    private SummaryTotal sumDailySummaries(
            List<DailySummary> summaries) {
        int kcalTotal = summaries.stream()
                .mapToInt(DailySummary::getKcalTotal)
                .sum();
        float carbG = (float) summaries.stream()
                .mapToDouble(DailySummary::getCarbG)
                .sum();
        float proteinG = (float) summaries.stream()
                .mapToDouble(DailySummary::getProteinG)
                .sum();
        float fatG = (float) summaries.stream()
                .mapToDouble(DailySummary::getFatG)
                .sum();
        List<Integer> scores = summaries.stream()
                .map(DailySummary::getBalanceScore)
                .filter(score -> score != null)
                .toList();
        Integer balanceScore = scores.isEmpty()
                ? null
                : Math.round((float) scores.stream()
                        .mapToInt(Integer::intValue)
                        .average()
                        .orElse(0));
        return new SummaryTotal(
                kcalTotal, carbG, proteinG, fatG, balanceScore);
    }

    // 주간 조회 시작일이 월요일인지 검증한다.
    private void validateWeekStart(LocalDate weekStart) {
        if (weekStart.getDayOfWeek() != DayOfWeek.MONDAY) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    // 월 파라미터가 1부터 12 사이인지 검증한다.
    private void validateMonth(int month) {
        if (month < 1 || month > 12) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    // 연도 파라미터가 서비스에서 허용하는 범위인지 검증한다.
    private void validateYear(int year) {
        if (year < MIN_YEAR || year > MAX_YEAR) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    // 조회 대상 사용자가 존재하는지 확인한다.
    private User findUser(Long userId) {
        User user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        return user;
    }

    // 사용자의 가장 최근 식사 기록부터 연속된 일수(Streak)를 계산한다.
    // 오늘 또는 어제 식사 기록이 없다면 연속 기록은 0일이다.
    public int calculateStreakDays(Long userId) {
        List<LocalDate> dates = statisticsMapper.findDoneMealDates(userId);
        if (dates.isEmpty()) {
            return 0;
        }

        LocalDate today = LocalDate.now(java.time.ZoneId.of("Asia/Seoul"));
        LocalDate lastDate = dates.get(dates.size() - 1);

        if (!lastDate.equals(today) && !lastDate.equals(today.minusDays(1))) {
            return 0;
        }

        int streak = 1;
        for (int i = dates.size() - 2; i >= 0; i--) {
            LocalDate expected = dates.get(i + 1).minusDays(1);
            if (dates.get(i).equals(expected)) {
                streak++;
            } else {
                break;
            }
        }
        return streak;
    }

    private record SummaryTotal(
            int kcalTotal,
            float carbG,
            float proteinG,
            float fatG,
            Integer balanceScore) {
    }
}
