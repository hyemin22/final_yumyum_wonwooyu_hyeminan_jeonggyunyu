package com.yumyum.backend.story.controller;

import com.yumyum.backend.story.dto.StoryListResponse;
import com.yumyum.backend.story.service.StoryService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me/stories")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class MyStoryController {

    private final StoryService storyService;

    // 로그인 사용자의 스토리 라이브러리를 최신순으로 페이지네이션 조회한다.
    @GetMapping
    public ResponseEntity<StoryListResponse> getMyStories(
            @AuthenticationPrincipal Long userId,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(storyService.getMyStories(userId, cursor, limit));
    }
}
