package com.yumyum.backend.profile.service;

import com.yumyum.backend.meal.service.MyPhotoService;
import com.yumyum.backend.profile.dto.MySummaryResponse;
import com.yumyum.backend.recipe.service.MyRecipeListService;
import com.yumyum.backend.recipe.service.SavedRecipeService;
import com.yumyum.backend.story.service.StoryService;
import com.yumyum.backend.statistics.service.StatisticsQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 마이페이지 허브 집계 — 각 도메인 서비스의 개수만 모아 조립한다(도메인 간 의존은 만들지 않음).
// 5개 통계를 한 트랜잭션으로 묶어 일관된 스냅샷을 보장한다(허브 합계 원자성).
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MySummaryService {

    private final MyPhotoService myPhotoService;
    private final MyRecipeListService myRecipeListService;
    private final SavedRecipeService savedRecipeService;
    private final StoryService storyService;
    private final StatisticsQueryService statisticsQueryService;

    public MySummaryResponse getSummary(Long userId) {
        return new MySummaryResponse(
                myPhotoService.countMyPhotos(userId),
                myRecipeListService.countMyRecipes(userId),
                savedRecipeService.countSavedRecipes(userId),
                storyService.countMyStories(userId),
                statisticsQueryService.calculateStreakDays(userId));
    }
}
