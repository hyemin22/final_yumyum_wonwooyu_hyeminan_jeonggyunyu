package com.yumyum.backend.story.controller;

import com.yumyum.backend.story.dto.PhotoSourceResponse;
import com.yumyum.backend.story.dto.StoryCreateRequest;
import com.yumyum.backend.story.dto.StoryResponse;
import com.yumyum.backend.story.service.StoryService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/stories")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class StoryController {

    private final StoryService storyService;

    // 지정한 날짜의 끼니 사진 중 스토리에 넣을 수 있는 사진 목록을 조회한다.
    @GetMapping("/photo-sources")
    public ResponseEntity<List<PhotoSourceResponse>> getPhotoSources(
            @AuthenticationPrincipal Long userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(storyService.getPhotoSources(userId, date));
    }

    // 선택한 끼니로 스토리를 생성하고 데이터(합계·photos)를 즉시 반환한다.
    @PostMapping
    public ResponseEntity<StoryResponse> createStory(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody StoryCreateRequest request) {
        return ResponseEntity.ok(storyService.createStory(userId, request));
    }

    // 본인 소유 스토리 단건을 조회한다.
    @GetMapping("/{storyId}")
    public ResponseEntity<StoryResponse> getStory(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long storyId) {
        return ResponseEntity.ok(storyService.getStory(userId, storyId));
    }

    // 본인 소유 스토리를 삭제한다.
    @DeleteMapping("/{storyId}")
    public ResponseEntity<Void> deleteStory(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long storyId) {
        storyService.deleteStory(userId, storyId);
        return ResponseEntity.noContent().build();
    }
}
