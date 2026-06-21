package com.yumyum.backend.meal.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.common.storage.PhotoValidator;
import com.yumyum.backend.meal.domain.Food;
import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.domain.MealFoodItem;
import com.yumyum.backend.meal.dto.AddMealItemRequest;
import com.yumyum.backend.meal.dto.MealCreateResponse;
import com.yumyum.backend.meal.dto.MealDetailResponse;
import com.yumyum.backend.meal.dto.MealFoodItemResponse;
import com.yumyum.backend.meal.dto.MealSummaryResponse;
import com.yumyum.backend.meal.dto.UpdateMealItemRequest;
import com.yumyum.backend.meal.dto.UpdateMealRequest;
import com.yumyum.backend.meal.mapper.FoodMapper;
import com.yumyum.backend.meal.mapper.MealEntryMapper;
import com.yumyum.backend.meal.mapper.MealFoodItemMapper;
import com.yumyum.backend.meal.query.MealFoodName;
import com.yumyum.backend.statistics.service.SummaryAggregationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MealServiceTest {

    private static final ZoneId SEOUL_ZONE = ZoneId.of("Asia/Seoul");

    @Mock
    MealEntryMapper mealEntryMapper;

    @Mock
    MealFoodItemMapper mealFoodItemMapper;

    @Mock
    FoodMapper foodMapper;

    @Mock
    PhotoStorage photoStorage;

    @Mock
    PhotoValidator photoValidator;

    @Mock
    MealAnalysisService mealAnalysisService;

    @Mock
    SummaryAggregationService summaryAggregationService;

    @InjectMocks
    MealService mealService;

    // Builds a meal entry owned by a user for service tests.
    private MealEntry mealEntry(long id, long userId, String status) {
        return mealEntry(id, userId, status, todayAtNoon());
    }

    // Builds a meal entry with a custom eatenAt value for date policy tests.
    private MealEntry mealEntry(
            long id,
            long userId,
            String status,
            LocalDateTime eatenAt) {
        MealEntry entry = new MealEntry();
        entry.setId(id);
        entry.setUserId(userId);
        entry.setStatus(status);
        entry.setSlot("breakfast");
        entry.setEatenAt(eatenAt);
        return entry;
    }

    // Builds a meal food item used by item mutation tests.
    private MealFoodItem mealFoodItem(
            long id,
            long mealEntryId,
            Long foodId,
            float grams) {
        MealFoodItem item = new MealFoodItem();
        item.setId(id);
        item.setMealEntryId(mealEntryId);
        item.setFoodId(foodId);
        item.setGrams(grams);
        item.setName("test food");
        item.setIsAiEstimated(foodId == null);
        return item;
    }

    // Builds a food master row used by food-based nutrition calculation tests.
    private Food food(
            long id,
            int kcal,
            float carbG,
            float proteinG,
            float fatG) {
        Food food = new Food();
        food.setId(id);
        food.setName("chicken breast");
        food.setKcal(kcal);
        food.setCarbG(carbG);
        food.setProteinG(proteinG);
        food.setFatG(fatG);
        return food;
    }

    @Test
    @DisplayName("Register meal stores photo and starts analysis")
    void registerMeal_success() {
        MultipartFile photo = mock(MultipartFile.class);
        when(photoValidator.validate(photo)).thenReturn("JPEG");
        when(photoStorage.store(eq(photo), anyString(), eq("JPEG")))
                .thenReturn("meals/1/abc.jpg");
        doAnswer(invocation -> {
            MealEntry entry = invocation.getArgument(0);
            entry.setId(10L);
            return null;
        }).when(mealEntryMapper).insert(any());

        MealCreateResponse result = mealService.registerMeal(
                1L, photo, "lunch", null, todayAtNoon());

        assertThat(result.getMealId()).isEqualTo(10L);
        assertThat(result.getStatus()).isEqualTo("analyzing");
        verify(mealEntryMapper).updateStatus(10L, "analyzing");
        verify(mealAnalysisService).analyze(10L);
    }

    @Test
    @DisplayName("Register meal deletes uploaded photo when DB insert fails")
    void registerMeal_insertFails_deletesUploadedPhoto() {
        MultipartFile photo = mock(MultipartFile.class);
        when(photoValidator.validate(photo)).thenReturn("JPEG");
        when(photoStorage.store(eq(photo), anyString(), eq("JPEG")))
                .thenReturn("meals/1/abc.jpg");
        doThrow(new RuntimeException("DB error"))
                .when(mealEntryMapper).insert(any());

        assertThatThrownBy(() -> mealService.registerMeal(
                1L, photo, "lunch", null, todayAtNoon()))
                .isInstanceOf(RuntimeException.class);

        verify(photoStorage).delete("meals/1/abc.jpg");
        verify(mealAnalysisService, never()).analyze(any());
    }

    // ─── getMeals ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("날짜별 목록 조회 — 음식 항목이 있으면 food_names 배열에 이름이 담긴다")
    void getMeals_음식항목있으면_food_names포함() {
        MealEntry entry = mealEntry(1L, 1L, "done");
        when(mealEntryMapper.findByUserAndDateRange(eq(1L), any(), any()))
                .thenReturn(List.of(entry));
        when(mealFoodItemMapper.findNamesByMealEntryIds(List.of(1L)))
                .thenReturn(List.of(
                        new MealFoodName(1L, "닭가슴살"),
                        new MealFoodName(1L, "현미밥")));

        List<MealSummaryResponse> result = mealService.getMeals(1L, LocalDate.now());

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getFoodNames()).containsExactly("닭가슴살", "현미밥");
    }

    @Test
    @DisplayName("날짜별 목록 조회 — 음식 항목이 없으면 food_names는 빈 배열이다")
    void getMeals_음식항목없으면_food_names빈배열() {
        MealEntry entry = mealEntry(1L, 1L, "analyzing");
        when(mealEntryMapper.findByUserAndDateRange(eq(1L), any(), any()))
                .thenReturn(List.of(entry));
        when(mealFoodItemMapper.findNamesByMealEntryIds(List.of(1L)))
                .thenReturn(List.of());

        List<MealSummaryResponse> result = mealService.getMeals(1L, LocalDate.now());

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getFoodNames()).isEmpty();
    }

    // ─── getMeal ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("Register past-date meal throws MEAL_DATE_NOT_ALLOWED")
    void registerMeal_pastDate_throwsMealDateNotAllowed() {
        MultipartFile photo = mock(MultipartFile.class);
        LocalDateTime yesterday =
                LocalDate.now(SEOUL_ZONE).minusDays(1).atTime(12, 0);

        assertMealDateNotAllowed(() -> mealService.registerMeal(
                1L, photo, "lunch", null, yesterday));

        verifyNoInteractions(photoValidator, photoStorage);
        verify(mealEntryMapper, never()).insert(any());
    }

    @Test
    @DisplayName("Register future-date meal throws MEAL_DATE_NOT_ALLOWED")
    void registerMeal_futureDate_throwsMealDateNotAllowed() {
        MultipartFile photo = mock(MultipartFile.class);
        LocalDateTime tomorrow =
                LocalDate.now(SEOUL_ZONE).plusDays(1).atTime(12, 0);

        assertMealDateNotAllowed(() -> mealService.registerMeal(
                1L, photo, "lunch", null, tomorrow));

        verifyNoInteractions(photoValidator, photoStorage);
        verify(mealEntryMapper, never()).insert(any());
    }

    @Test
    @DisplayName("Get meal returns detail")
    void getMeal_success() {
        when(mealEntryMapper.findById(1L))
                .thenReturn(mealEntry(1L, 1L, "done"));
        when(mealFoodItemMapper.findByMealEntryId(1L))
                .thenReturn(List.of(mealFoodItem(20L, 1L, null, 100f)));

        MealDetailResponse result = mealService.getMeal(1L, 1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getItems()).hasSize(1);
    }

    @Test
    @DisplayName("Get missing meal throws MEAL_NOT_FOUND")
    void getMeal_missing_throwsMealNotFound() {
        when(mealEntryMapper.findById(99L)).thenReturn(null);

        assertThatThrownBy(() -> mealService.getMeal(1L, 99L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.MEAL_NOT_FOUND);
    }

    @Test
    @DisplayName("Get another user's meal throws MEAL_NOT_FOUND")
    void getMeal_notOwner_throwsMealNotFound() {
        when(mealEntryMapper.findById(1L))
                .thenReturn(mealEntry(1L, 2L, "done"));

        assertThatThrownBy(() -> mealService.getMeal(1L, 1L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.MEAL_NOT_FOUND);
    }

    @Test
    @DisplayName("Update meal changes mutable fields only")
    void updateMeal_success() {
        MealEntry entry = mealEntry(1L, 1L, "done");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);
        when(mealFoodItemMapper.findByMealEntryId(1L)).thenReturn(List.of());

        UpdateMealRequest request = new UpdateMealRequest();
        request.setSlotLabel("brunch");

        MealDetailResponse result =
                mealService.updateMeal(1L, 1L, request);

        assertThat(result.getSlot()).isEqualTo("breakfast");
        assertThat(result.getSlotLabel()).isEqualTo("brunch");
        verify(mealEntryMapper).updateFields(any());
        verifyNoInteractions(summaryAggregationService);
    }

    @Test
    @DisplayName("Update past-date meal throws MEAL_DATE_NOT_ALLOWED")
    void updateMeal_pastDate_throwsMealDateNotAllowed() {
        when(mealEntryMapper.findById(1L))
                .thenReturn(pastMealEntry());

        assertMealDateNotAllowed(() -> mealService.updateMeal(
                1L, 1L, new UpdateMealRequest()));

        verify(mealEntryMapper, never()).updateFields(any());
        verifyNoInteractions(summaryAggregationService);
    }

    @Test
    @DisplayName("Delete meal removes items before meal")
    void deleteMeal_success() {
        MealEntry entry = mealEntry(1L, 1L, "done");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);

        mealService.deleteMeal(1L, 1L);

        verify(mealFoodItemMapper).deleteByMealEntryId(1L);
        verify(mealEntryMapper).delete(1L);
        verify(summaryAggregationService).recalculateForDate(
                1L, entry.getEatenAt().toLocalDate());
    }

    @Test
    @DisplayName("Delete meal deletes photo when photo exists")
    void deleteMeal_deletesPhoto() {
        MealEntry entry = mealEntry(1L, 1L, "done");
        entry.setPhotoUrl("meals/1/abc.jpg");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);

        mealService.deleteMeal(1L, 1L);

        verify(photoStorage).delete("meals/1/abc.jpg");
    }

    // AI 원본 응답(meals/ai-raw/{id}.json)도 사진과 같은 S3 정리 대상이므로,
    // 사진이 없는 끼니(텍스트 직접 입력 등)를 삭제해도 항상 정리되어야 한다.
    @Test
    @DisplayName("Delete meal deletes AI raw response regardless of photo")
    void deleteMeal_deletesRawResponse() {
        MealEntry entry = mealEntry(1L, 1L, "done");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);

        mealService.deleteMeal(1L, 1L);

        verify(photoStorage).delete("meals/ai-raw/1.json");
    }

    @Test
    @DisplayName("Delete meal does not propagate raw response delete failure")
    void deleteMeal_rawResponseDeleteFails_doesNotPropagate() {
        MealEntry entry = mealEntry(1L, 1L, "done");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);
        doThrow(new RuntimeException("S3 error"))
                .when(photoStorage).delete("meals/ai-raw/1.json");

        assertThatCode(() -> mealService.deleteMeal(1L, 1L))
                .doesNotThrowAnyException();

        verify(mealEntryMapper).delete(1L);
    }

    @Test
    @DisplayName("Delete meal does not propagate photo delete failure")
    void deleteMeal_photoDeleteFails_doesNotPropagate() {
        MealEntry entry = mealEntry(1L, 1L, "done");
        entry.setPhotoUrl("meals/1/abc.jpg");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);
        doThrow(new RuntimeException("S3 error"))
                .when(photoStorage).delete("meals/1/abc.jpg");

        assertThatCode(() -> mealService.deleteMeal(1L, 1L))
                .doesNotThrowAnyException();

        verify(mealEntryMapper).delete(1L);
    }

    @Test
    @DisplayName("Delete past-date meal throws MEAL_DATE_NOT_ALLOWED")
    void deleteMeal_pastDate_throwsMealDateNotAllowed() {
        when(mealEntryMapper.findById(1L))
                .thenReturn(pastMealEntry());

        assertMealDateNotAllowed(() -> mealService.deleteMeal(1L, 1L));

        verify(mealFoodItemMapper, never()).deleteByMealEntryId(any());
        verify(mealEntryMapper, never()).delete(any());
        verifyNoInteractions(summaryAggregationService);
    }

    @Test
    @DisplayName("Add item calculates nutrition from food")
    void addItem_foodId_calculatesNutrition() {
        MealEntry entry = mealEntry(1L, 1L, "done");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);
        when(foodMapper.findById(5L))
                .thenReturn(food(5L, 200, 30f, 10f, 5f));
        when(mealFoodItemMapper.findByMealEntryId(1L))
                .thenReturn(List.of());

        AddMealItemRequest request = new AddMealItemRequest();
        request.setFoodId(5L);
        request.setName("ignored");
        request.setGrams(200f);

        MealFoodItemResponse result =
                mealService.addItem(1L, 1L, request);

        assertThat(result.getName()).isEqualTo("chicken breast");
        assertThat(result.getKcal()).isEqualTo(400);
        assertThat(result.getIsAiEstimated()).isFalse();
        verify(mealEntryMapper).updateFields(any());
        verify(summaryAggregationService).recalculateForDate(
                1L, entry.getEatenAt().toLocalDate());
    }

    @Test
    @DisplayName("Add item keeps null nutrition fields")
    void addItem_nullFoodNutrition_keepsNullFields() {
        MealEntry entry = mealEntry(1L, 1L, "done");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);
        Food food = new Food();
        food.setId(5L);
        food.setName("unknown nutrition");
        when(foodMapper.findById(5L)).thenReturn(food);
        when(mealFoodItemMapper.findByMealEntryId(1L))
                .thenReturn(List.of());

        AddMealItemRequest request = new AddMealItemRequest();
        request.setFoodId(5L);
        request.setGrams(100f);

        MealFoodItemResponse result =
                mealService.addItem(1L, 1L, request);

        assertThat(result.getKcal()).isNull();
        assertThat(result.getCarbG()).isNull();
        assertThat(result.getProteinG()).isNull();
        assertThat(result.getFatG()).isNull();
        verify(summaryAggregationService).recalculateForDate(
                1L, entry.getEatenAt().toLocalDate());
    }

    @Test
    @DisplayName("Add item without food id stores request name")
    void addItem_withoutFoodId_storesRequestName() {
        MealEntry entry = mealEntry(1L, 1L, "done");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);
        when(mealFoodItemMapper.findByMealEntryId(1L))
                .thenReturn(List.of());

        AddMealItemRequest request = new AddMealItemRequest();
        request.setName("custom food");
        request.setGrams(150f);

        MealFoodItemResponse result =
                mealService.addItem(1L, 1L, request);

        assertThat(result.getName()).isEqualTo("custom food");
        assertThat(result.getFoodId()).isNull();
        verify(foodMapper, never()).findById(any());
        verify(summaryAggregationService).recalculateForDate(
                1L, entry.getEatenAt().toLocalDate());
    }

    @Test
    @DisplayName("Add item with missing food throws FOOD_NOT_FOUND")
    void addItem_missingFood_throwsFoodNotFound() {
        when(mealEntryMapper.findById(1L))
                .thenReturn(mealEntry(1L, 1L, "done"));
        when(foodMapper.findById(99L)).thenReturn(null);

        AddMealItemRequest request = new AddMealItemRequest();
        request.setFoodId(99L);
        request.setName("food");
        request.setGrams(100f);

        assertThatThrownBy(() -> mealService.addItem(1L, 1L, request))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.FOOD_NOT_FOUND);

        verifyNoInteractions(summaryAggregationService);
    }

    @Test
    @DisplayName("Add item to past-date meal throws MEAL_DATE_NOT_ALLOWED")
    void addItem_pastDate_throwsMealDateNotAllowed() {
        when(mealEntryMapper.findById(1L))
                .thenReturn(pastMealEntry());

        assertMealDateNotAllowed(() -> mealService.addItem(
                1L, 1L, new AddMealItemRequest()));

        verify(mealFoodItemMapper, never()).insert(any());
        verifyNoInteractions(summaryAggregationService);
    }

    @Test
    @DisplayName("Update item recalculates nutrition from food")
    void updateItem_grams_recalculatesNutrition() {
        MealEntry entry = mealEntry(1L, 1L, "done");
        MealFoodItem item = mealFoodItem(20L, 1L, 5L, 100f);
        when(mealEntryMapper.findById(1L)).thenReturn(entry);
        when(mealFoodItemMapper.findById(20L)).thenReturn(item);
        when(foodMapper.findById(5L))
                .thenReturn(food(5L, 200, 30f, 10f, 5f));
        when(mealFoodItemMapper.findByMealEntryId(1L))
                .thenReturn(List.of(item));

        UpdateMealItemRequest request = new UpdateMealItemRequest();
        request.setGrams(50f);

        MealFoodItemResponse result =
                mealService.updateItem(1L, 1L, 20L, request);

        assertThat(result.getGrams()).isEqualTo(50f);
        assertThat(result.getKcal()).isEqualTo(100);
        verify(mealFoodItemMapper).update(any());
        verify(mealEntryMapper).updateFields(any());
        verify(summaryAggregationService).recalculateForDate(
                1L, entry.getEatenAt().toLocalDate());
    }

    @Test
    @DisplayName("Update item without food id rescales snapshot nutrition")
    void updateItem_withoutFoodId_rescalesSnapshotNutrition() {
        MealEntry entry = mealEntry(1L, 1L, "done");
        MealFoodItem item = mealFoodItem(20L, 1L, null, 200f);
        item.setKcal(310);
        item.setCarbG(68.6f);
        item.setProteinG(5.6f);
        item.setFatG(0.6f);
        when(mealEntryMapper.findById(1L)).thenReturn(entry);
        when(mealFoodItemMapper.findById(20L)).thenReturn(item);
        when(mealFoodItemMapper.findByMealEntryId(1L))
                .thenReturn(List.of(item));

        UpdateMealItemRequest request = new UpdateMealItemRequest();
        request.setGrams(100f);

        MealFoodItemResponse result =
                mealService.updateItem(1L, 1L, 20L, request);

        assertThat(result.getGrams()).isEqualTo(100f);
        assertThat(result.getKcal()).isEqualTo(155);
        assertThat(result.getCarbG()).isEqualTo(34.3f);
        verify(foodMapper, never()).findById(any());
        verify(mealFoodItemMapper).update(any());
        verify(summaryAggregationService).recalculateForDate(
                1L, entry.getEatenAt().toLocalDate());
    }

    @Test
    @DisplayName("Update missing item throws MEAL_ITEM_NOT_FOUND")
    void updateItem_missing_throwsMealItemNotFound() {
        when(mealEntryMapper.findById(1L))
                .thenReturn(mealEntry(1L, 1L, "done"));
        when(mealFoodItemMapper.findById(99L)).thenReturn(null);

        assertThatThrownBy(() -> mealService.updateItem(
                1L, 1L, 99L, new UpdateMealItemRequest()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.MEAL_ITEM_NOT_FOUND);

        verifyNoInteractions(summaryAggregationService);
    }

    @Test
    @DisplayName("Update item in past-date meal throws MEAL_DATE_NOT_ALLOWED")
    void updateItem_pastDate_throwsMealDateNotAllowed() {
        when(mealEntryMapper.findById(1L))
                .thenReturn(pastMealEntry());

        assertMealDateNotAllowed(() -> mealService.updateItem(
                1L, 1L, 20L, new UpdateMealItemRequest()));

        verify(mealFoodItemMapper, never()).findById(any());
        verify(mealFoodItemMapper, never()).update(any());
        verifyNoInteractions(summaryAggregationService);
    }

    @Test
    @DisplayName("Delete item recalculates meal totals")
    void deleteItem_success() {
        MealEntry entry = mealEntry(1L, 1L, "done");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);
        when(mealFoodItemMapper.findById(20L))
                .thenReturn(mealFoodItem(20L, 1L, null, 100f));
        when(mealFoodItemMapper.findByMealEntryId(1L))
                .thenReturn(List.of());

        mealService.deleteItem(1L, 1L, 20L);

        verify(mealFoodItemMapper).delete(20L);
        verify(mealEntryMapper).updateFields(any());
        verify(summaryAggregationService).recalculateForDate(
                1L, entry.getEatenAt().toLocalDate());
    }

    @Test
    @DisplayName("Delete item in past-date meal throws MEAL_DATE_NOT_ALLOWED")
    void deleteItem_pastDate_throwsMealDateNotAllowed() {
        when(mealEntryMapper.findById(1L))
                .thenReturn(pastMealEntry());

        assertMealDateNotAllowed(() -> mealService.deleteItem(1L, 1L, 20L));

        verify(mealFoodItemMapper, never()).findById(any());
        verify(mealFoodItemMapper, never()).delete(any());
        verifyNoInteractions(summaryAggregationService);
    }

    // Returns today's noon in the service timezone.
    private LocalDateTime todayAtNoon() {
        return LocalDate.now(SEOUL_ZONE).atTime(12, 0);
    }

    // Builds a previous-day meal entry for current-date restriction tests.
    private MealEntry pastMealEntry() {
        return mealEntry(
                1L,
                1L,
                "done",
                LocalDate.now(SEOUL_ZONE).minusDays(1).atTime(12, 0));
    }

    // Verifies the current-date restriction error code.
    private void assertMealDateNotAllowed(
            org.assertj.core.api.ThrowableAssert.ThrowingCallable action) {
        assertThatThrownBy(action)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.MEAL_DATE_NOT_ALLOWED);
    }
}
