package com.yumyum.backend.common.exception;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest
@Import({GlobalExceptionHandler.class, GlobalExceptionHandlerTest.FakeControllerConfig.class})
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private com.yumyum.backend.auth.jwt.JwtProvider jwtProvider;

    @MockitoBean
    private com.yumyum.backend.auth.service.AuthService authService;

    @MockitoBean
    private com.yumyum.backend.meal.service.MealService mealService;

    @MockitoBean
    private com.yumyum.backend.meal.service.FoodService foodService;

    @MockitoBean
    private com.yumyum.backend.profile.service.ProfileService profileService;

    @MockitoBean
    private com.yumyum.backend.recipe.service.RecipeService recipeService;

    @MockitoBean
    private com.yumyum.backend.recipe.service.TagService tagService;

    @MockitoBean
    private com.yumyum.backend.recipe.service.SavedRecipeService savedRecipeService;

    @MockitoBean
    private com.yumyum.backend.story.service.StoryService storyService;

    @MockitoBean
    private com.yumyum.backend.chat.service.ChatService chatService;

    // StatisticsController·StatisticsStatsController가 공통으로 의존하는데 누락돼 있던 mock —
    // 전체 컨트롤러 스캔(@WebMvcTest, 인자 없음) 시 빈 생성 순서에 따라서만 드러나던 기존 갭을 보강
    @MockitoBean
    private com.yumyum.backend.statistics.service.StatisticsQueryService statisticsQueryService;

    @TestConfiguration
    static class FakeControllerConfig {
        @Bean
        FakeController fakeController() {
            return new FakeController();
        }
    }

    @RestController
    static class FakeController {

        @GetMapping("/test/business-exception")
        void throwBusiness() {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }

        @GetMapping("/test/unknown-exception")
        void throwUnknown() {
            throw new RuntimeException("예상치 못한 오류");
        }
    }

    @Test
    @WithMockUser
    @DisplayName("BusinessException — 해당 ErrorCode의 status·code·message 반환")
    void businessException_returnsErrorResponse() throws Exception {
        mockMvc.perform(get("/test/business-exception"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").value(ErrorCode.USER_NOT_FOUND.getMessage()));
    }

    @Test
    @WithMockUser
    @DisplayName("처리되지 않은 예외 — 500 INTERNAL_ERROR 반환")
    void unhandledException_returns500() throws Exception {
        mockMvc.perform(get("/test/unknown-exception"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.detail").value(ErrorCode.INTERNAL_ERROR.getMessage()));
    }
}
