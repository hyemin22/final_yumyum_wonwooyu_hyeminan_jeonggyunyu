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
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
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

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MealCreateResponse> registerMeal(
            @AuthenticationPrincipal Long userId,
            @RequestParam("photo") MultipartFile photo,
            @RequestParam String slot,
            @RequestParam(name = "slot_label", required = false) String slotLabel,
            @RequestParam(name = "eaten_at") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime eatenAt) {
        return ResponseEntity.ok(mealService.registerMeal(userId, photo, slot, slotLabel, eatenAt));
    }

    @GetMapping
    public ResponseEntity<List<MealSummaryResponse>> getMeals(
            @AuthenticationPrincipal Long userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(mealService.getMeals(userId, date));
    }

    @GetMapping("/{mealId}")
    public ResponseEntity<MealDetailResponse> getMeal(@AuthenticationPrincipal Long userId, @PathVariable Long mealId) {
        return ResponseEntity.ok(mealService.getMeal(userId, mealId));
    }

    @GetMapping("/{mealId}/status")
    public ResponseEntity<MealStatusResponse> getMealStatus(@AuthenticationPrincipal Long userId, @PathVariable Long mealId) {
        return ResponseEntity.ok(mealService.getMealStatus(userId, mealId));
    }

    @PatchMapping("/{mealId}")
    public ResponseEntity<MealDetailResponse> updateMeal(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long mealId,
            @Valid @RequestBody UpdateMealRequest request) {
        return ResponseEntity.ok(mealService.updateMeal(userId, mealId, request));
    }

    @DeleteMapping("/{mealId}")
    public ResponseEntity<Void> deleteMeal(@AuthenticationPrincipal Long userId, @PathVariable Long mealId) {
        mealService.deleteMeal(userId, mealId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{mealId}/items")
    public ResponseEntity<MealFoodItemResponse> addItem(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long mealId,
            @Valid @RequestBody AddMealItemRequest request) {
        return ResponseEntity.ok(mealService.addItem(userId, mealId, request));
    }

    @PatchMapping("/{mealId}/items/{foodItemId}")
    public ResponseEntity<MealFoodItemResponse> updateItem(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long mealId,
            @PathVariable Long foodItemId,
            @Valid @RequestBody UpdateMealItemRequest request) {
        return ResponseEntity.ok(mealService.updateItem(userId, mealId, foodItemId, request));
    }

    @DeleteMapping("/{mealId}/items/{foodItemId}")
    public ResponseEntity<Void> deleteItem(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long mealId,
            @PathVariable Long foodItemId) {
        mealService.deleteItem(userId, mealId, foodItemId);
        return ResponseEntity.noContent().build();
    }
}
