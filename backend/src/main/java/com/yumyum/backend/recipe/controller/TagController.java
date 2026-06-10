package com.yumyum.backend.recipe.controller;

import com.yumyum.backend.recipe.dto.TagListResponse;
import com.yumyum.backend.recipe.service.TagService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tags")
@RequiredArgsConstructor
public class TagController {

    private final TagService tagService;

    // 전체 공개 레시피를 기준으로 많이 사용된 태그를 조회한다
    @GetMapping
    public ResponseEntity<TagListResponse> getTags(
            @RequestParam(defaultValue = "8") Integer limit) {
        return ResponseEntity.ok(tagService.getPopularTags(limit));
    }
}
