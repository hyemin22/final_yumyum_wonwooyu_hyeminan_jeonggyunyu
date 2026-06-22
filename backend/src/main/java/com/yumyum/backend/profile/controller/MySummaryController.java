package com.yumyum.backend.profile.controller;

import com.yumyum.backend.profile.dto.MySummaryResponse;
import com.yumyum.backend.profile.service.MySummaryService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me/summary")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class MySummaryController {

    private final MySummaryService mySummaryService;

    // 마이페이지 허브용 내 사진·영상·저장·스토리 개수를 한 번에 조회한다.
    @GetMapping
    public ResponseEntity<MySummaryResponse> getSummary(
            @AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(mySummaryService.getSummary(userId));
    }
}
