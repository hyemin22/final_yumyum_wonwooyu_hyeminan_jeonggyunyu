package com.yumyum.backend.meal.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.meal.domain.Food;
import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.domain.MealFoodItem;
import com.yumyum.backend.meal.dto.*;
import com.yumyum.backend.meal.mapper.FoodMapper;
import com.yumyum.backend.meal.mapper.MealEntryMapper;
import com.yumyum.backend.meal.mapper.MealFoodItemMapper;
import com.yumyum.backend.meal.query.MealFoodName;
import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.common.storage.PhotoValidator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MealServiceTest {

    @Mock MealEntryMapper mealEntryMapper;
    @Mock MealFoodItemMapper mealFoodItemMapper;
    @Mock FoodMapper foodMapper;
    @Mock PhotoStorage photoStorage;
    @Mock PhotoValidator photoValidator;
    @Mock MealAnalysisService mealAnalysisService;
    @InjectMocks MealService mealService;

    private MealEntry mealEntry(long id, long userId, String status) {
        MealEntry entry = new MealEntry();
        entry.setId(id);
        entry.setUserId(userId);
        entry.setStatus(status);
        entry.setSlot("breakfast");
        entry.setEatenAt(LocalDateTime.now());
        return entry;
    }

    private MealFoodItem mealFoodItem(long id, long mealEntryId, Long foodId, float grams) {
        MealFoodItem item = new MealFoodItem();
        item.setId(id);
        item.setMealEntryId(mealEntryId);
        item.setFoodId(foodId);
        item.setGrams(grams);
        item.setName("테스트 음식");
        item.setIsAiEstimated(foodId == null);
        return item;
    }

    private Food food(long id, int kcal, float carbG, float proteinG, float fatG) {
        Food food = new Food();
        food.setId(id);
        food.setName("닭가슴살");
        food.setKcal(kcal);
        food.setCarbG(carbG);
        food.setProteinG(proteinG);
        food.setFatG(fatG);
        return food;
    }

    // ─── registerMeal ─────────────────────────────────────────────────────

    @Test
    @DisplayName("끼니 등록 — 사진 저장 후 분석 시작, status=analyzing 즉시 반환")
    void registerMeal_성공() {
        MultipartFile photo = mock(MultipartFile.class);
        when(photoValidator.validate(photo)).thenReturn("JPEG");
        when(photoStorage.store(eq(photo), anyString(), eq("JPEG"))).thenReturn("meals/1/abc.jpg");
        doAnswer(invocation -> {
            MealEntry entry = invocation.getArgument(0);
            entry.setId(10L);
            return null;
        }).when(mealEntryMapper).insert(any());

        MealCreateResponse res = mealService.registerMeal(1L, photo, "lunch", null, LocalDateTime.now());

        assertThat(res.getMealId()).isEqualTo(10L);
        assertThat(res.getStatus()).isEqualTo("analyzing");
        verify(mealEntryMapper).updateStatus(10L, "analyzing");
        verify(mealAnalysisService).analyze(10L);
    }

    @Test
    @DisplayName("끼니 등록 — DB 저장 실패 시 업로드된 S3 사진 정리 후 예외 전파")
    void registerMeal_DB저장실패_S3사진정리() {
        MultipartFile photo = mock(MultipartFile.class);
        when(photoValidator.validate(photo)).thenReturn("JPEG");
        when(photoStorage.store(eq(photo), anyString(), eq("JPEG"))).thenReturn("meals/1/abc.jpg");
        doThrow(new RuntimeException("DB 오류")).when(mealEntryMapper).insert(any());

        assertThatThrownBy(() -> mealService.registerMeal(1L, photo, "lunch", null, LocalDateTime.now()))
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
    @DisplayName("끼니 상세 조회 성공")
    void getMeal_성공() {
        when(mealEntryMapper.findById(1L)).thenReturn(mealEntry(1L, 1L, "done"));
        when(mealFoodItemMapper.findByMealEntryId(1L)).thenReturn(List.of(mealFoodItem(20L, 1L, null, 100f)));

        MealDetailResponse res = mealService.getMeal(1L, 1L);

        assertThat(res.getId()).isEqualTo(1L);
        assertThat(res.getItems()).hasSize(1);
    }

    @Test
    @DisplayName("존재하지 않는 끼니 조회 → MEAL_NOT_FOUND")
    void getMeal_없음_예외() {
        when(mealEntryMapper.findById(99L)).thenReturn(null);

        assertThatThrownBy(() -> mealService.getMeal(1L, 99L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.MEAL_NOT_FOUND);
    }

    @Test
    @DisplayName("타인의 끼니 조회 → MEAL_NOT_FOUND (소유권 검증)")
    void getMeal_소유자아님_예외() {
        when(mealEntryMapper.findById(1L)).thenReturn(mealEntry(1L, 2L, "done"));

        assertThatThrownBy(() -> mealService.getMeal(1L, 1L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.MEAL_NOT_FOUND);
    }

    // ─── updateMeal ───────────────────────────────────────────────────────

    @Test
    @DisplayName("끼니 직접 수정 — 변경 필드만 반영")
    void updateMeal_성공() {
        MealEntry entry = mealEntry(1L, 1L, "done");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);
        when(mealFoodItemMapper.findByMealEntryId(1L)).thenReturn(List.of());

        UpdateMealRequest req = new UpdateMealRequest();
        req.setSlotLabel("아점");

        MealDetailResponse res = mealService.updateMeal(1L, 1L, req);

        assertThat(res.getSlot()).isEqualTo("breakfast");
        assertThat(res.getSlotLabel()).isEqualTo("아점");
        verify(mealEntryMapper).updateFields(any());
    }

    // ─── deleteMeal ───────────────────────────────────────────────────────

    @Test
    @DisplayName("끼니 삭제 — 음식 항목 먼저 삭제 후 끼니 삭제")
    void deleteMeal_성공() {
        when(mealEntryMapper.findById(1L)).thenReturn(mealEntry(1L, 1L, "done"));

        mealService.deleteMeal(1L, 1L);

        verify(mealFoodItemMapper).deleteByMealEntryId(1L);
        verify(mealEntryMapper).delete(1L);
    }

    @Test
    @DisplayName("끼니 삭제 — 사진이 있으면 S3에서도 삭제")
    void deleteMeal_사진삭제() {
        MealEntry entry = mealEntry(1L, 1L, "done");
        entry.setPhotoUrl("meals/1/abc.jpg");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);

        mealService.deleteMeal(1L, 1L);

        verify(photoStorage).delete("meals/1/abc.jpg");
    }

    @Test
    @DisplayName("끼니 삭제 — S3 사진 삭제 실패해도 DB 삭제는 유지되고 예외가 전파되지 않음")
    void deleteMeal_사진삭제실패해도_예외전파안됨() {
        MealEntry entry = mealEntry(1L, 1L, "done");
        entry.setPhotoUrl("meals/1/abc.jpg");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);
        doThrow(new RuntimeException("S3 오류")).when(photoStorage).delete("meals/1/abc.jpg");

        assertThatCode(() -> mealService.deleteMeal(1L, 1L)).doesNotThrowAnyException();

        verify(mealEntryMapper).delete(1L);
    }

    // ─── addItem ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("음식 항목 추가 — food_id 있으면 기준량 대비 영양 자동 계산")
    void addItem_foodId있음_영양계산() {
        when(mealEntryMapper.findById(1L)).thenReturn(mealEntry(1L, 1L, "done"));
        when(foodMapper.findById(5L)).thenReturn(food(5L, 200, 30f, 10f, 5f));
        when(mealFoodItemMapper.findByMealEntryId(1L)).thenReturn(List.of());

        AddMealItemRequest req = new AddMealItemRequest();
        req.setFoodId(5L);
        req.setName("무시되는 이름");
        req.setGrams(200f);

        MealFoodItemResponse res = mealService.addItem(1L, 1L, req);

        assertThat(res.getName()).isEqualTo("닭가슴살");
        assertThat(res.getKcal()).isEqualTo(400);
        assertThat(res.getIsAiEstimated()).isFalse();
        verify(mealEntryMapper).updateFields(any());
    }

    @Test
    @DisplayName("음식 항목 추가 — 영양 정보가 NULL인 음식은 해당 필드 null로 저장")
    void addItem_food영양정보NULL() {
        when(mealEntryMapper.findById(1L)).thenReturn(mealEntry(1L, 1L, "done"));
        Food food = new Food();
        food.setId(5L);
        food.setName("정보없는음식");
        when(foodMapper.findById(5L)).thenReturn(food);
        when(mealFoodItemMapper.findByMealEntryId(1L)).thenReturn(List.of());

        AddMealItemRequest req = new AddMealItemRequest();
        req.setFoodId(5L);
        req.setGrams(100f);

        MealFoodItemResponse res = mealService.addItem(1L, 1L, req);

        assertThat(res.getKcal()).isNull();
        assertThat(res.getCarbG()).isNull();
        assertThat(res.getProteinG()).isNull();
        assertThat(res.getFatG()).isNull();
    }

    @Test
    @DisplayName("음식 항목 추가 — food_id 없으면 입력값 그대로 저장")
    void addItem_foodId없음() {
        when(mealEntryMapper.findById(1L)).thenReturn(mealEntry(1L, 1L, "done"));
        when(mealFoodItemMapper.findByMealEntryId(1L)).thenReturn(List.of());

        AddMealItemRequest req = new AddMealItemRequest();
        req.setName("직접입력음식");
        req.setGrams(150f);

        MealFoodItemResponse res = mealService.addItem(1L, 1L, req);

        assertThat(res.getName()).isEqualTo("직접입력음식");
        assertThat(res.getFoodId()).isNull();
        verify(foodMapper, never()).findById(any());
    }

    @Test
    @DisplayName("존재하지 않는 food_id로 항목 추가 → FOOD_NOT_FOUND")
    void addItem_food없음_예외() {
        when(mealEntryMapper.findById(1L)).thenReturn(mealEntry(1L, 1L, "done"));
        when(foodMapper.findById(99L)).thenReturn(null);

        AddMealItemRequest req = new AddMealItemRequest();
        req.setFoodId(99L);
        req.setName("음식");
        req.setGrams(100f);

        assertThatThrownBy(() -> mealService.addItem(1L, 1L, req))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.FOOD_NOT_FOUND);
    }

    // ─── updateItem ───────────────────────────────────────────────────────

    @Test
    @DisplayName("음식 항목 그램 수정 — food 기준 영양 재계산")
    void updateItem_그램수정_재계산() {
        MealFoodItem item = mealFoodItem(20L, 1L, 5L, 100f);
        when(mealEntryMapper.findById(1L)).thenReturn(mealEntry(1L, 1L, "done"));
        when(mealFoodItemMapper.findById(20L)).thenReturn(item);
        when(foodMapper.findById(5L)).thenReturn(food(5L, 200, 30f, 10f, 5f));
        when(mealFoodItemMapper.findByMealEntryId(1L)).thenReturn(List.of(item));

        UpdateMealItemRequest req = new UpdateMealItemRequest();
        req.setGrams(50f);

        MealFoodItemResponse res = mealService.updateItem(1L, 1L, 20L, req);

        assertThat(res.getGrams()).isEqualTo(50f);
        assertThat(res.getKcal()).isEqualTo(100);
        verify(mealFoodItemMapper).update(any());
        verify(mealEntryMapper).updateFields(any());
    }

    @Test
    @DisplayName("음식 항목 그램 수정 — food_id 없는 항목(AI 추정)은 grams 비율로 영양소 스케일링")
    void updateItem_foodId없음_grams비율로영양재계산() {
        MealFoodItem item = mealFoodItem(20L, 1L, null, 200f);
        item.setKcal(310);
        item.setCarbG(68.6f);
        item.setProteinG(5.6f);
        item.setFatG(0.6f);
        when(mealEntryMapper.findById(1L)).thenReturn(mealEntry(1L, 1L, "done"));
        when(mealFoodItemMapper.findById(20L)).thenReturn(item);
        when(mealFoodItemMapper.findByMealEntryId(1L)).thenReturn(List.of(item));

        UpdateMealItemRequest req = new UpdateMealItemRequest();
        req.setGrams(100f);

        MealFoodItemResponse res = mealService.updateItem(1L, 1L, 20L, req);

        assertThat(res.getGrams()).isEqualTo(100f);
        assertThat(res.getKcal()).isEqualTo(155);
        assertThat(res.getCarbG()).isEqualTo(34.3f);
        verify(foodMapper, never()).findById(any());
        verify(mealFoodItemMapper).update(any());
    }

    @Test
    @DisplayName("존재하지 않는 음식 항목 수정 → MEAL_ITEM_NOT_FOUND")
    void updateItem_없음_예외() {
        when(mealEntryMapper.findById(1L)).thenReturn(mealEntry(1L, 1L, "done"));
        when(mealFoodItemMapper.findById(99L)).thenReturn(null);

        assertThatThrownBy(() -> mealService.updateItem(1L, 1L, 99L, new UpdateMealItemRequest()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.MEAL_ITEM_NOT_FOUND);
    }

    // ─── deleteItem ───────────────────────────────────────────────────────

    @Test
    @DisplayName("음식 항목 삭제 — 삭제 후 끼니 총량 재계산")
    void deleteItem_성공() {
        when(mealEntryMapper.findById(1L)).thenReturn(mealEntry(1L, 1L, "done"));
        when(mealFoodItemMapper.findById(20L)).thenReturn(mealFoodItem(20L, 1L, null, 100f));
        when(mealFoodItemMapper.findByMealEntryId(1L)).thenReturn(List.of());

        mealService.deleteItem(1L, 1L, 20L);

        verify(mealFoodItemMapper).delete(20L);
        verify(mealEntryMapper).updateFields(any());
    }
}
