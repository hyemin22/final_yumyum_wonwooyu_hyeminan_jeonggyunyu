package com.yumyum.backend.meal.controller;

import com.yumyum.backend.meal.dto.FoodSearchResponse;
import com.yumyum.backend.meal.service.FoodService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/foods")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Validated
public class FoodController {

    private final FoodService foodService;

    @GetMapping("/search")
    public ResponseEntity<FoodSearchResponse> search(
            @RequestParam String q,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int limit) {
        return ResponseEntity.ok(foodService.search(q, cursor, limit));
    }
}
