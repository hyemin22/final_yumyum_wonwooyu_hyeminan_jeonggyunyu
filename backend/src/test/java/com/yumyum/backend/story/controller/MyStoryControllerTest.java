package com.yumyum.backend.story.controller;

import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import com.yumyum.backend.story.domain.Story;
import com.yumyum.backend.story.dto.StoryListResponse;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MyStoryController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class MyStoryControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean StoryService storyService;
    @MockitoBean JwtProvider jwtProvider;

    private static final long USER_ID = 3L;
    private static final String BEARER = "Bearer valid-token";

    // 각 테스트에서 사용할 인증된 사용자 JWT 정보를 구성한다.
    @BeforeEach
    void stubJwt() {
        Claims claims = mock(Claims.class);
        when(jwtProvider.getClaims("valid-token")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("access");
        when(claims.getSubject()).thenReturn(String.valueOf(USER_ID));
    }

    // 내 스토리 목록을 최신순 cursor 페이지네이션으로 조회한다.
    @Test
    @DisplayName("내 스토리 목록 조회 성공 → 200")
    void getMyStories_success() throws Exception {
        StoryResponse item = new StoryResponse(story(),
                List.of(new StoryPhotoResponse(10L, "https://cdn/stories/1.png", 0)));
        when(storyService.getMyStories(USER_ID, null, null))
                .thenReturn(new StoryListResponse(List.of(item), "next-cursor"));

        mockMvc.perform(get("/me/stories")
                        .header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(1))
                .andExpect(jsonPath("$.items[0].total_kcal").value(640))
                .andExpect(jsonPath("$.items[0].photos[0].photo_url").value("https://cdn/stories/1.png"))
                .andExpect(jsonPath("$.next_cursor").value("next-cursor"));
    }

    // cursor·limit 쿼리 파라미터를 그대로 서비스에 전달한다.
    @Test
    @DisplayName("내 스토리 목록 조회 — cursor·limit 전달")
    void getMyStories_withCursorAndLimit() throws Exception {
        when(storyService.getMyStories(USER_ID, "abc", 5))
                .thenReturn(new StoryListResponse(List.of(), null));

        mockMvc.perform(get("/me/stories")
                        .header("Authorization", BEARER)
                        .queryParam("cursor", "abc")
                        .queryParam("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.next_cursor").doesNotExist());

        verify(storyService).getMyStories(USER_ID, "abc", 5);
    }

    // 인증 없이 호출하면 서비스 실행 전에 401을 반환한다.
    @Test
    @DisplayName("내 스토리 목록 조회 인증 없음 → 401")
    void getMyStories_unauthenticated() throws Exception {
        mockMvc.perform(get("/me/stories"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(storyService);
    }

    private Story story() {
        Story story = new Story();
        story.setId(1L);
        story.setUserId(USER_ID);
        story.setKind("today");
        story.setStoryDate(LocalDate.of(2026, 6, 10));
        story.setTotalKcal(640);
        story.setCarbG(72f);
        story.setProteinG(38f);
        story.setFatG(22f);
        story.setCreatedAt(LocalDateTime.of(2026, 6, 10, 12, 0));
        return story;
    }
}
