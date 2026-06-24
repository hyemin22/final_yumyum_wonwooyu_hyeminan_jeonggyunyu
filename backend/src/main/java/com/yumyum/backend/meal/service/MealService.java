package com.yumyum.backend.meal.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.meal.domain.Food;
import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.domain.MealFoodItem;
import com.yumyum.backend.meal.dto.AddMealItemRequest;
import com.yumyum.backend.meal.dto.MealCreateResponse;
import com.yumyum.backend.meal.dto.MealDetailResponse;
import com.yumyum.backend.meal.dto.MealFoodItemResponse;
import com.yumyum.backend.meal.dto.MealStatusResponse;
import com.yumyum.backend.meal.dto.MealSummaryResponse;
import com.yumyum.backend.meal.dto.UpdateMealItemRequest;
import com.yumyum.backend.meal.dto.UpdateMealRequest;
import com.yumyum.backend.meal.mapper.FoodMapper;
import com.yumyum.backend.meal.mapper.MealEntryMapper;
import com.yumyum.backend.meal.mapper.MealFoodItemMapper;
import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.common.storage.PhotoValidator;
import com.yumyum.backend.statistics.service.SummaryAggregationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MealService {

    private static final ZoneId SEOUL_ZONE =
            ZoneId.of("Asia/Seoul");

    private final MealEntryMapper mealEntryMapper;
    private final MealFoodItemMapper mealFoodItemMapper;
    private final FoodMapper foodMapper;
    private final PhotoStorage photoStorage;
    private final PhotoValidator photoValidator;
    private final MealAnalysisService mealAnalysisService;
    private final SummaryAggregationService summaryAggregationService;

    public MealCreateResponse registerMeal(Long userId, MultipartFile photo, String slot, String slotLabel, LocalDateTime eatenAt) {
        validateCurrentDate(eatenAt);

        String format = photoValidator.validate(photo);
        String photoKey = photoStorage.store(photo, "meals/" + userId, format);

        MealEntry entry = new MealEntry();
        entry.setUserId(userId);
        entry.setEatenAt(eatenAt);
        entry.setSlot(slot);
        entry.setSlotLabel(slotLabel);
        entry.setPhotoUrl(photoKey);
        entry.setStatus("uploaded");
        try {
            mealEntryMapper.insert(entry);
        } catch (RuntimeException e) {
            // INSERT 실패 시 이미 업로드된 S3 객체가 고아로 남지 않도록 정리
            photoStorage.delete(photoKey);
            throw e;
        }

        // analyze()는 별도 트랜잭션에서 findById로 이 row를 조회하므로,
        // 이 메서드의 INSERT가 커밋된 후에 실행되어야 row를 찾을 수 있음.
        // updateStatus() 실패 등으로 이 트랜잭션이 롤백되면 업로드된 S3 사진도 함께 정리
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    mealAnalysisService.analyze(entry.getId());
                }

                @Override
                public void afterCompletion(int status) {
                    if (status != TransactionSynchronization.STATUS_COMMITTED) {
                        photoStorage.delete(photoKey);
                    }
                }
            });
        } else {
            mealAnalysisService.analyze(entry.getId());
        }

        mealEntryMapper.updateStatus(entry.getId(), "analyzing");

        return new MealCreateResponse(entry.getId(), "analyzing");
    }

    @Transactional(readOnly = true)
    public List<MealSummaryResponse> getMeals(Long userId, LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = start.plusDays(1);
        List<MealEntry> entries = mealEntryMapper.findByUserAndDateRange(userId, start, end);
        if (entries.isEmpty()) {
            return List.of();
        }
        List<Long> mealIds = entries.stream().map(MealEntry::getId).toList();
        Map<Long, List<String>> namesByMeal = mealFoodItemMapper.findNamesByMealEntryIds(mealIds)
                .stream()
                .collect(Collectors.groupingBy(
                        row -> row.mealEntryId(),
                        Collectors.mapping(row -> row.name(), Collectors.toList())));
        return entries.stream()
                .map(entry -> new MealSummaryResponse(
                        entry,
                        resolvePhotoUrl(entry),
                        namesByMeal.getOrDefault(entry.getId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public MealDetailResponse getMeal(Long userId, Long mealId) {
        MealEntry entry = findOwnedMeal(userId, mealId);
        return new MealDetailResponse(entry, mealFoodItemMapper.findByMealEntryId(mealId), resolvePhotoUrl(entry));
    }

    @Transactional(readOnly = true)
    public MealStatusResponse getMealStatus(Long userId, Long mealId) {
        return new MealStatusResponse(findOwnedMeal(userId, mealId).getStatus());
    }

    public MealDetailResponse updateMeal(Long userId, Long mealId, UpdateMealRequest request) {
        MealEntry entry = findOwnedMeal(userId, mealId);
        validateCurrentDate(entry.getEatenAt());

        if (request.getSlot() != null) entry.setSlot(request.getSlot());
        if (request.getSlotLabel() != null) entry.setSlotLabel(request.getSlotLabel());
        mealEntryMapper.updateFields(entry);

        return new MealDetailResponse(entry, mealFoodItemMapper.findByMealEntryId(mealId), resolvePhotoUrl(entry));
    }

    public void deleteMeal(Long userId, Long mealId) {
        MealEntry entry = findOwnedMeal(userId, mealId);
        validateCurrentDate(entry.getEatenAt());

        Long deletedUserId = entry.getUserId();
        LocalDate deletedDate = entry.getEatenAt().toLocalDate();
        mealFoodItemMapper.deleteByMealEntryId(mealId);
        mealEntryMapper.delete(mealId);
        summaryAggregationService.recalculateForDate(
                deletedUserId, deletedDate);

        String photoKey = entry.getPhotoUrl();
        // AI 분석 원본 응답(raw)도 사진과 같은 키 규칙(GmsMealAnalyzer)으로 저장되므로 같이 정리한다.
        // 분석 중인 끼니를 삭제하면 비동기 분석이 삭제 이후 raw를 다시 쓰는 레이스가 남지만,
        // meal_entry row가 이미 없어 해당 raw는 고아 객체로만 남고 데이터 정합성에는 영향이 없다.
        String rawResponseKey = "meals/ai-raw/" + mealId + ".json";

        // DB 삭제가 롤백되면 S3 자원은 남겨야 하므로 커밋된 경우에만 삭제.
        // 이미 DB 삭제는 끝난 뒤이므로, S3 삭제 실패가 API 응답을 500으로 만들지 않도록 로그만 남김
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != TransactionSynchronization.STATUS_COMMITTED) {
                        return;
                    }
                    deleteStorageQuietly(rawResponseKey);
                    if (photoKey != null) {
                        deleteStorageQuietly(photoKey);
                    }
                }
            });
        } else {
            deleteStorageQuietly(rawResponseKey);
            if (photoKey != null) {
                deleteStorageQuietly(photoKey);
            }
        }
    }

    private void deleteStorageQuietly(String key) {
        try {
            photoStorage.delete(key);
        } catch (RuntimeException e) {
            log.error("끼니 삭제 후 S3 자원 삭제 실패 (정리 필요): key={}", key, e);
        }
    }

    public MealFoodItemResponse addItem(Long userId, Long mealId, AddMealItemRequest request) {
        MealEntry entry = findOwnedMeal(userId, mealId);
        validateCurrentDate(entry.getEatenAt());

        MealFoodItem item = new MealFoodItem();
        item.setMealEntryId(mealId);
        item.setFoodId(request.getFoodId());
        item.setGrams(request.getGrams());
        item.setIsAiEstimated(false);

        if (request.getFoodId() != null) {
            Food food = findFood(request.getFoodId());
            item.setName(food.getName());
            applyFoodNutrition(item, food, request.getGrams());
        } else {
            item.setName(request.getName());
        }

        mealFoodItemMapper.insert(item);
        recalculateTotals(entry);
        recalculateStatistics(entry);
        return new MealFoodItemResponse(item);
    }

    public MealFoodItemResponse updateItem(Long userId, Long mealId, Long itemId, UpdateMealItemRequest request) {
        MealEntry entry = findOwnedMeal(userId, mealId);
        validateCurrentDate(entry.getEatenAt());

        MealFoodItem item = findOwnedItem(mealId, itemId);

        if (request.getGrams() != null) {
            Float newGrams = request.getGrams();
            if (item.getFoodId() != null) {
                applyFoodNutrition(item, findFood(item.getFoodId()), newGrams);
            } else if (item.getGrams() != null && item.getGrams() > 0) {
                // food_id 없는 항목(AI 추정 등)은 기존 grams 대비 비율로 영양소 스케일링
                rescaleNutrition(item, newGrams / item.getGrams());
            }
            item.setGrams(newGrams);
        }

        mealFoodItemMapper.update(item);
        recalculateTotals(entry);
        recalculateStatistics(entry);
        return new MealFoodItemResponse(item);
    }

    public void deleteItem(Long userId, Long mealId, Long itemId) {
        MealEntry entry = findOwnedMeal(userId, mealId);
        validateCurrentDate(entry.getEatenAt());

        findOwnedItem(mealId, itemId);

        mealFoodItemMapper.delete(itemId);
        recalculateTotals(entry);
        recalculateStatistics(entry);
    }

    // food 영양성분은 100g(ml) 기준: 기준값 × (grams ÷ 100). 영양 정보가 없는 음식은 null 유지
    private void applyFoodNutrition(MealFoodItem item, Food food, Float grams) {
        float ratio = grams / 100f;
        item.setKcal(food.getKcal() != null ? Math.round(food.getKcal() * ratio) : null);
        item.setCarbG(food.getCarbG() != null ? food.getCarbG() * ratio : null);
        item.setProteinG(food.getProteinG() != null ? food.getProteinG() * ratio : null);
        item.setFatG(food.getFatG() != null ? food.getFatG() * ratio : null);
    }

    // food_id 없는 항목의 grams 변경 시, 기존 영양소 값을 grams 비율만큼 스케일링
    private void rescaleNutrition(MealFoodItem item, float ratio) {
        if (item.getKcal() != null) item.setKcal(Math.round(item.getKcal() * ratio));
        if (item.getCarbG() != null) item.setCarbG(item.getCarbG() * ratio);
        if (item.getProteinG() != null) item.setProteinG(item.getProteinG() * ratio);
        if (item.getFatG() != null) item.setFatG(item.getFatG() * ratio);
    }

    private void recalculateTotals(MealEntry entry) {
        List<MealFoodItem> items = mealFoodItemMapper.findByMealEntryId(entry.getId());
        entry.setKcal((int) sumNullable(items, MealFoodItem::getKcal));
        entry.setCarbG(sumNullable(items, MealFoodItem::getCarbG));
        entry.setProteinG(sumNullable(items, MealFoodItem::getProteinG));
        entry.setFatG(sumNullable(items, MealFoodItem::getFatG));
        mealEntryMapper.updateFields(entry);
    }

    // Recalculates statistics for the meal's eaten date after item changes.
    private void recalculateStatistics(MealEntry entry) {
        summaryAggregationService.recalculateForDate(
                entry.getUserId(),
                entry.getEatenAt().toLocalDate());
    }

    // Verifies that the meal date is today in the service timezone before mutation.
    private void validateCurrentDate(LocalDateTime eatenAt) {
        LocalDate today = LocalDate.now(SEOUL_ZONE);
        if (!eatenAt.toLocalDate().equals(today)) {
            throw new BusinessException(
                    ErrorCode.MEAL_DATE_NOT_ALLOWED);
        }
    }

    private float sumNullable(List<MealFoodItem> items, Function<MealFoodItem, ? extends Number> extractor) {
        return (float) items.stream()
                .map(extractor)
                .filter(Objects::nonNull)
                .mapToDouble(Number::doubleValue)
                .sum();
    }

    private MealEntry findOwnedMeal(Long userId, Long mealId) {
        MealEntry entry = mealEntryMapper.findById(mealId);
        if (entry == null || !entry.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.MEAL_NOT_FOUND);
        }
        return entry;
    }

    private MealFoodItem findOwnedItem(Long mealId, Long itemId) {
        MealFoodItem item = mealFoodItemMapper.findById(itemId);
        if (item == null || !item.getMealEntryId().equals(mealId)) {
            throw new BusinessException(ErrorCode.MEAL_ITEM_NOT_FOUND);
        }
        return item;
    }

    /**
     * 끼니 사진 원본 바이트를 서버 사이드로 가져온다 (same-origin 캔버스 프록시용).
     * 소유권 검증 포함 — 타인의 끼니 ID로 접근하면 MEAL_NOT_FOUND.
     */
    @Transactional(readOnly = true)
    public byte[] getMealPhotoBytes(Long userId, Long mealId) {
        MealEntry entry = findOwnedMeal(userId, mealId);
        String photoKey = entry.getPhotoUrl();
        if (photoKey == null) {
            throw new BusinessException(ErrorCode.MEAL_NOT_FOUND);
        }
        return photoStorage.fetchBytes(photoKey);
    }

    // meal_entry.photo_url에는 S3 key가 저장됨 → 응답 시 presigned URL로 변환
    private String resolvePhotoUrl(MealEntry entry) {
        String photoKey = entry.getPhotoUrl();
        return photoKey != null ? photoStorage.toUrl(photoKey) : null;
    }

    private Food findFood(Long foodId) {
        Food food = foodMapper.findById(foodId);
        if (food == null) {
            throw new BusinessException(ErrorCode.FOOD_NOT_FOUND);
        }
        return food;
    }
}
