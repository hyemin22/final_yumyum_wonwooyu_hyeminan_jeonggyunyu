package com.yumyum.backend.story.controller;

import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.dto.MealSummaryResponse;
import com.yumyum.backend.story.domain.Story;
import com.yumyum.backend.story.dto.PhotoSourceResponse;
import com.yumyum.backend.story.dto.StoryPhotoResponse;
import com.yumyum.backend.story.dto.StoryResponse;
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

    @BeforeEach
    void stubJwt() {
        Claims claims = mock(Claims.class);
        when(jwtProvider.getClaims("valid-token")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("access");
        when(claims.getSubject()).thenReturn(String.valueOf(USER_ID));
    }

    // 그날 분석완료·사진 있는 끼니를 영양과 함께 조회한다.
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
                .andExpect(jsonPath("$[0].photo_url").value("https://photo/1.jpg"))
                .andExpect(jsonPath("$[0].kcal").value(400));
    }

    @Test
    @DisplayName("스토리 사진 소재 조회 인증 없음 → 401")
    void getPhotoSources_unauthenticated() throws Exception {
        mockMvc.perform(get("/stories/photo-sources")
                        .queryParam("date", "2026-06-14"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(storyService);
    }

    // 끼니로 스토리를 생성하면 합계·photos 데이터를 반환한다.
    @Test
    @DisplayName("스토리 생성 성공 → 200")
    void createStory_success() throws Exception {
        when(storyService.createStory(eq(USER_ID), any())).thenReturn(storyResponse());

        mockMvc.perform(post("/stories")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"kind": "today", "photo_ids": [1, 2], "date": "2026-06-14"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.total_kcal").value(640))
                .andExpect(jsonPath("$.photos[0].photo_url").value("https://cdn/stories/1.png"))
                .andExpect(jsonPath("$.photos[0].order_idx").value(0));
    }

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

    @Test
    @DisplayName("스토리 단건 조회 성공 → 200")
    void getStory_success() throws Exception {
        when(storyService.getStory(USER_ID, 1L)).thenReturn(storyResponse());

        mockMvc.perform(get("/stories/1")
                        .header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.total_kcal").value(640))
                .andExpect(jsonPath("$.photos[0].photo_url").value("https://cdn/stories/1.png"));
    }

    @Test
    @DisplayName("스토리 단건 조회 — 없음 → 404")
    void getStory_notFound() throws Exception {
        when(storyService.getStory(USER_ID, 1L))
                .thenThrow(new BusinessException(ErrorCode.STORY_NOT_FOUND));

        mockMvc.perform(get("/stories/1")
                        .header("Authorization", BEARER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STORY_NOT_FOUND"));
    }

    @Test
    @DisplayName("스토리 삭제 성공 → 204")
    void deleteStory_success() throws Exception {
        mockMvc.perform(delete("/stories/1")
                        .header("Authorization", BEARER))
                .andExpect(status().isNoContent());

        verify(storyService).deleteStory(USER_ID, 1L);
    }

    private PhotoSourceResponse photoSource() {
        MealEntry entry = new MealEntry();
        entry.setId(1L);
        entry.setSlot("breakfast");
        entry.setStatus("done");
        entry.setEatenAt(LocalDateTime.of(2026, 6, 14, 8, 0));
        entry.setKcal(400);
        entry.setCarbG(40f);
        entry.setProteinG(20f);
        entry.setFatG(10f);
        return new PhotoSourceResponse(new MealSummaryResponse(entry, "https://photo/1.jpg", List.of()));
    }

    private StoryResponse storyResponse() {
        Story story = new Story();
        story.setId(1L);
        story.setUserId(USER_ID);
        story.setKind("today");
        story.setStoryDate(LocalDate.of(2026, 6, 14));
        story.setTotalKcal(640);
        story.setCarbG(72f);
        story.setProteinG(38f);
        story.setFatG(22f);
        story.setCreatedAt(LocalDateTime.of(2026, 6, 10, 12, 0));
        return new StoryResponse(story, List.of(new StoryPhotoResponse(10L, "https://cdn/stories/1.png", 0)));
    }
}
