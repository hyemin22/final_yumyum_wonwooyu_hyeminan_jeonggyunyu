package com.yumyum.backend.meal.controller;

import com.yumyum.backend.meal.dto.MealPhotoListResponse;
import com.yumyum.backend.meal.service.MyPhotoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "마이페이지")
@RestController
@RequestMapping("/me/photos")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class MyPhotoController {

    private final MyPhotoService myPhotoService;

    @Operation(
            summary = "내 사진 목록 조회",
            description = "분석완료(done)·사진 있는 끼니를 최신순(eaten_at DESC)으로 커서 페이지네이션 조회한다. "
                    + "각 항목의 photo_url은 매 조회 시 새로 발급되는 presigned S3 URL이라 TTL이 짧으니 장기 캐시·하드코딩 금지. "
                    + "cursor를 생략하면 첫 페이지를 반환하고, 응답의 next_cursor를 다음 요청의 cursor로 전달하면 이어서 조회한다. "
                    + "limit 기본 20, 최대 100.")
    @GetMapping
    public ResponseEntity<MealPhotoListResponse> getMyPhotos(
            @AuthenticationPrincipal Long userId,
            @Parameter(description = "이전 응답의 next_cursor 값") @RequestParam(required = false) String cursor,
            @Parameter(description = "페이지 크기(1~100, 기본 20)") @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(
                myPhotoService.getMyPhotos(userId, cursor, limit));
    }
}
