package com.yumyum.backend.profile.controller;

import com.yumyum.backend.profile.dto.MySummaryResponse;
import com.yumyum.backend.profile.service.MySummaryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "마이페이지")
@RestController
@RequestMapping("/me/summary")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class MySummaryController {

    private final MySummaryService mySummaryService;

    @Operation(
            summary = "마이페이지 집계 조회",
            description = "마이페이지 허브용 내 사진·영상·저장·스토리 개수를 한 번에 반환한다. "
                    + "각 도메인 개수만 모은 응답이며 목록은 /me/photos·/me/recipes·/me/saved·/me/stories로 조회한다.")
    @GetMapping
    public ResponseEntity<MySummaryResponse> getSummary(
            @AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(mySummaryService.getSummary(userId));
    }
}
