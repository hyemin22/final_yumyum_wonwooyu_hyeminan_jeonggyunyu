package com.yumyum.backend.profile.service;

import com.yumyum.backend.meal.service.MyPhotoService;
import com.yumyum.backend.profile.dto.MySummaryResponse;
import com.yumyum.backend.recipe.service.MyRecipeListService;
import com.yumyum.backend.recipe.service.SavedRecipeService;
import com.yumyum.backend.story.service.StoryService;
import com.yumyum.backend.statistics.service.StatisticsQueryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MySummaryServiceTest {

    @Mock MyPhotoService myPhotoService;
    @Mock MyRecipeListService myRecipeListService;
    @Mock SavedRecipeService savedRecipeService;
    @Mock StoryService storyService;
    @Mock StatisticsQueryService statisticsQueryService;
    @InjectMocks MySummaryService mySummaryService;

    // 각 도메인 개수와 연속 기록을 해당 응답 필드로 정확히 모아 반환한다.
    @Test
    @DisplayName("마이 요약 집계")
    void getSummary_aggregatesCounts() {
        when(myPhotoService.countMyPhotos(3L)).thenReturn(5L);
        when(myRecipeListService.countMyRecipes(3L)).thenReturn(3L);
        when(savedRecipeService.countSavedRecipes(3L)).thenReturn(8L);
        when(storyService.countMyStories(3L)).thenReturn(2L);
        when(statisticsQueryService.calculateStreakDays(3L)).thenReturn(12);

        MySummaryResponse result = mySummaryService.getSummary(3L);

        assertThat(result.getPhotos()).isEqualTo(5L);
        assertThat(result.getVideos()).isEqualTo(3L);
        assertThat(result.getSaved()).isEqualTo(8L);
        assertThat(result.getStories()).isEqualTo(2L);
        assertThat(result.getStreakDays()).isEqualTo(12);
    }
}
