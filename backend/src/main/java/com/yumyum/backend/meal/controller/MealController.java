package com.yumyum.backend.meal.controller;

import com.yumyum.backend.meal.dto.AddMealItemRequest;
import com.yumyum.backend.meal.dto.MealCreateResponse;
import com.yumyum.backend.meal.dto.MealDetailResponse;
import com.yumyum.backend.meal.dto.MealFoodItemResponse;
import com.yumyum.backend.meal.dto.MealStatusResponse;
import com.yumyum.backend.meal.dto.MealSummaryResponse;
import com.yumyum.backend.meal.dto.UpdateMealItemRequest;
import com.yumyum.backend.meal.dto.UpdateMealRequest;
import com.yumyum.backend.meal.service.MealService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/meals")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class MealController {

    private final MealService mealService;

    @Operation(summary = "끼니 등록", description = "식사 사진과 끼니 정보를 등록하고 AI 영양 분석을 비동기로 시작한다. 분석 진행 상태는 /meals/{mealId}/status로 폴링한다")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MealCreateResponse> registerMeal(
            @AuthenticationPrincipal Long userId,
            @RequestParam("photo") MultipartFile photo,
            @Parameter(example = "lunch", description = "breakfast, lunch, dinner, snack, custom 중 하나") @RequestParam String slot,
            @RequestParam(name = "slot_label", required = false) String slotLabel,
            @Parameter(example = "2026-06-10T12:30:00") @RequestParam(name = "eaten_at") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime eatenAt) {
        return ResponseEntity.ok(mealService.registerMeal(userId, photo, slot, slotLabel, eatenAt));
    }

    @Operation(summary = "하루 끼니 목록 조회", description = "지정한 날짜(eaten_at 기준)에 등록된 끼니 목록을 분석 상태와 함께 조회한다")
    @GetMapping
    public ResponseEntity<List<MealSummaryResponse>> getMeals(
            @AuthenticationPrincipal Long userId,
            @Parameter(example = "2026-06-10") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(mealService.getMeals(userId, date));
    }

    @Operation(summary = "끼니 상세 조회", description = "끼니의 분석 결과(총 kcal·탄단지), 음식 항목 목록, 사진 URL을 조회한다")
    @GetMapping("/{mealId}")
    public ResponseEntity<MealDetailResponse> getMeal(@AuthenticationPrincipal Long userId, @PathVariable Long mealId) {
        return ResponseEntity.ok(mealService.getMeal(userId, mealId));
    }

    @Operation(summary = "끼니 분석 상태 조회", description = "AI 분석 진행 상태(uploaded/analyzing/done/failed)를 폴링용으로 조회한다")
    @GetMapping("/{mealId}/status")
    public ResponseEntity<MealStatusResponse> getMealStatus(@AuthenticationPrincipal Long userId, @PathVariable Long mealId) {
        return ResponseEntity.ok(mealService.getMealStatus(userId, mealId));
    }

    @Operation(summary = "끼니 슬롯 정보 수정", description = "끼니의 slot/slot_label을 수정한다. kcal·탄단지 등 영양 총량은 음식 항목 합계로 자동 산출되므로 직접 수정할 수 없다")
    @PatchMapping("/{mealId}")
    public ResponseEntity<MealDetailResponse> updateMeal(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long mealId,
            @Valid @RequestBody UpdateMealRequest request) {
        return ResponseEntity.ok(mealService.updateMeal(userId, mealId, request));
    }

    @Operation(summary = "끼니 기록 삭제", description = "끼니와 그에 속한 음식 항목을 모두 삭제한다")
    @DeleteMapping("/{mealId}")
    public ResponseEntity<Void> deleteMeal(@AuthenticationPrincipal Long userId, @PathVariable Long mealId) {
        mealService.deleteMeal(userId, mealId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "끼니 사진 프록시", description = "스토리 캔버스 same-origin export용. 사진 바이트를 백엔드에서 중계해 crossOrigin canvas taint를 방지한다.")
    @GetMapping("/{mealId}/photo")
    public ResponseEntity<byte[]> getMealPhoto(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long mealId) {
        byte[] bytes = mealService.getMealPhotoBytes(userId, mealId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.IMAGE_JPEG_VALUE)
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=3600")
                .body(bytes);
    }

    @Operation(summary = "음식 항목 추가", description = "끼니에 음식 항목을 추가한다. food_id가 있으면 food 기준(100g당)으로 영양을 자동 계산하고, 없으면 입력값을 그대로 저장한다. 추가 후 끼니 총량이 재계산된다. AI 분석 결과에서 누락된 음식을 사용자가 직접 추가할 때 사용")
    @PostMapping("/{mealId}/items")
    public ResponseEntity<MealFoodItemResponse> addItem(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long mealId,
            @Valid @RequestBody AddMealItemRequest request) {
        return ResponseEntity.ok(mealService.addItem(userId, mealId, request));
    }

    @Operation(summary = "음식 항목 그램 수정", description = "음식 항목의 grams를 수정한다. food_id가 있으면 food 기준으로 영양을 재계산하고, 없으면(AI 추정 등) 기존 영양값을 grams 변경 비율만큼 스케일링한다. 수정 후 끼니 총량이 재계산된다. AI가 잘못 추정한 음식 양을 사용자가 보정할 때 사용")
    @PatchMapping("/{mealId}/items/{foodItemId}")
    public ResponseEntity<MealFoodItemResponse> updateItem(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long mealId,
            @PathVariable Long foodItemId,
            @Valid @RequestBody UpdateMealItemRequest request) {
        return ResponseEntity.ok(mealService.updateItem(userId, mealId, foodItemId, request));
    }

    @Operation(summary = "음식 항목 삭제", description = "음식 항목을 삭제한다. 삭제 후 끼니 총량이 재계산된다. AI가 잘못 인식한 음식을 사용자가 제거할 때 사용")
    @DeleteMapping("/{mealId}/items/{foodItemId}")
    public ResponseEntity<Void> deleteItem(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long mealId,
            @PathVariable Long foodItemId) {
        mealService.deleteItem(userId, mealId, foodItemId);
        return ResponseEntity.noContent().build();
    }
}
