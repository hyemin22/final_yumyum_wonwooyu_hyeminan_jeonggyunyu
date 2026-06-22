package com.yumyum.backend.meal.controller;

import com.yumyum.backend.meal.dto.MealPhotoListResponse;
import com.yumyum.backend.meal.service.MyPhotoService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me/photos")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class MyPhotoController {

    private final MyPhotoService myPhotoService;

    // 로그인 사용자의 분석완료·사진 있는 끼니 목록을 최신순·커서로 조회한다.
    @GetMapping
    public ResponseEntity<MealPhotoListResponse> getMyPhotos(
            @AuthenticationPrincipal Long userId,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(
                myPhotoService.getMyPhotos(userId, cursor, limit));
    }
}
