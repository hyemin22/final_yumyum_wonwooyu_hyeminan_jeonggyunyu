package com.yumyum.backend.story.controller;

import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import com.yumyum.backend.story.domain.Story;
import com.yumyum.backend.story.dto.PhotoSourceResponse;
import com.yumyum.backend.story.dto.StoryCreateResponse;
import com.yumyum.backend.story.dto.StoryResponse;
import com.yumyum.backend.story.dto.StoryStatusResponse;
import com.yumyum.backend.story.service.StoryService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StoryController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class StoryControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean StoryService storyService;
    @MockitoBean JwtProvider jwtProvider;

    private static final long USER_ID = 3L;
    private static final String BEARER = "Bearer valid-token";

    // 각 테스트에서 사용할 인증된 사용자 JWT 정보를 구성한다.
    @BeforeEach
    void stubJwt() {
        Claims claims = mock(Claims.class);
        when(jwtProvider.getClaims("valid-token"))
                .thenReturn(claims);
        when(claims.get("type", String.class))
                .thenReturn("access");
        when(claims.getSubject())
                .thenReturn(String.valueOf(USER_ID));
    }

    // 지정한 날짜의 끼니 사진 목록을 조회한다.
    @Test
    @DisplayName("스토리 사진 소재 조회 성공 → 200")
    void getPhotoSources_success() throws Exception {
        when(storyService.getPhotoSources(USER_ID, LocalDate.of(2026, 6, 14)))
                .thenReturn(List.of(photoSource()));

        mockMvc.perform(get("/stories/photo-sources")
                        .header("Authorization", BEARER)
                        .queryParam("date", "2026-06-14"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].meal_entry_id").value(1))
                .andExpect(jsonPath("$[0].photo_url").value("https://photo/1.jpg"));
    }

    // 인증 없이 호출하면 서비스 실행 전에 401을 반환한다.
    @Test
    @DisplayName("스토리 사진 소재 조회 인증 없음 → 401")
    void getPhotoSources_unauthenticated() throws Exception {
        mockMvc.perform(get("/stories/photo-sources")
                        .queryParam("date", "2026-06-14"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(storyService);
    }

    // 끼니 사진들로 스토리 렌더를 시작하면 story_id와 rendering 상태를 반환한다.
    @Test
    @DisplayName("스토리 생성 성공 → 200")
    void createStory_success() throws Exception {
        when(storyService.createStory(eq(USER_ID), any()))
                .thenReturn(new StoryCreateResponse(10L, "rendering"));

        mockMvc.perform(post("/stories")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"kind": "today", "photo_ids": [1, 2], "date": "2026-06-14"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.story_id").value(10))
                .andExpect(jsonPath("$.status").value("rendering"));
    }

    // photo_ids가 비어 있으면 요청 검증에서 400을 반환한다.
    @Test
    @DisplayName("스토리 생성 — photo_ids 비어있음 → 400")
    void createStory_validationFails() throws Exception {
        mockMvc.perform(post("/stories")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"kind": "today", "photo_ids": [], "date": "2026-06-14"}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(storyService);
    }

    // 스토리 렌더 진행 상태를 폴링용으로 조회한다.
    @Test
    @DisplayName("스토리 상태 조회 성공 → 200")
    void getStoryStatus_success() throws Exception {
        when(storyService.getStoryStatus(USER_ID, 1L))
                .thenReturn(new StoryStatusResponse("done", "https://cdn/stories/1.png"));

        mockMvc.perform(get("/stories/1/status")
                        .header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("done"))
                .andExpect(jsonPath("$.rendered_url").value("https://cdn/stories/1.png"));
    }

    // 본인 소유 스토리 단건을 snake_case 응답으로 조회한다.
    @Test
    @DisplayName("스토리 단건 조회 성공 → 200")
    void getStory_success() throws Exception {
        when(storyService.getStory(USER_ID, 1L))
                .thenReturn(new StoryResponse(story(), "https://cdn/stories/1.png"));

        mockMvc.perform(get("/stories/1")
                        .header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.kind").value("today"))
                .andExpect(jsonPath("$.status").value("done"))
                .andExpect(jsonPath("$.rendered_url").value("https://cdn/stories/1.png"));
    }

    // 존재하지 않는 스토리는 공통 404 오류를 반환한다.
    @Test
    @DisplayName("스토리 단건 조회 — 스토리 없음 → 404")
    void getStory_notFound() throws Exception {
        when(storyService.getStory(USER_ID, 1L))
                .thenThrow(new BusinessException(ErrorCode.STORY_NOT_FOUND));

        mockMvc.perform(get("/stories/1")
                        .header("Authorization", BEARER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STORY_NOT_FOUND"));
    }

    // 본인 소유 스토리를 삭제하면 204를 반환한다.
    @Test
    @DisplayName("스토리 삭제 성공 → 204")
    void deleteStory_success() throws Exception {
        mockMvc.perform(delete("/stories/1")
                        .header("Authorization", BEARER))
                .andExpect(status().isNoContent());

        verify(storyService).deleteStory(USER_ID, 1L);
    }

    private PhotoSourceResponse photoSource() {
        return new PhotoSourceResponse(new com.yumyum.backend.meal.dto.MealSummaryResponse(
                mealEntry(), "https://photo/1.jpg"));
    }

    private com.yumyum.backend.meal.domain.MealEntry mealEntry() {
        com.yumyum.backend.meal.domain.MealEntry entry = new com.yumyum.backend.meal.domain.MealEntry();
        entry.setId(1L);
        entry.setSlot("breakfast");
        entry.setEatenAt(LocalDateTime.of(2026, 6, 14, 8, 0));
        return entry;
    }

    private Story story() {
        Story story = new Story();
        story.setId(1L);
        story.setUserId(USER_ID);
        story.setKind("today");
        story.setStatus("done");
        story.setRenderedUrl("stories/1.png");
        story.setCreatedAt(LocalDateTime.of(2026, 6, 10, 12, 0));
        return story;
    }
}
