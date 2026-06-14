package com.yumyum.backend.story.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.meal.service.MealService;
import com.yumyum.backend.story.domain.Story;
import com.yumyum.backend.story.dto.PhotoSourceResponse;
import com.yumyum.backend.story.dto.StoryListResponse;
import com.yumyum.backend.story.dto.StoryResponse;
import com.yumyum.backend.story.mapper.StoryMapper;
import com.yumyum.backend.story.support.StoryCursor;
import com.yumyum.backend.story.support.StoryCursorCodec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StoryService {

    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 100;

    private final StoryMapper storyMapper;
    private final StoryCursorCodec storyCursorCodec;
    private final MealService mealService;
    private final PhotoStorage photoStorage;

    // 지정한 날짜에 사진이 있는 끼니 목록을 스토리 소재로 조회한다.
    public List<PhotoSourceResponse> getPhotoSources(Long userId, LocalDate date) {
        return mealService.getMeals(userId, date).stream()
                .filter(meal -> meal.getPhotoUrl() != null)
                .map(PhotoSourceResponse::new)
                .toList();
    }

    // 로그인 사용자의 스토리 목록을 최신순으로 페이지네이션 조회한다.
    public StoryListResponse getMyStories(Long userId, String encodedCursor, Integer requestedLimit) {
        int limit = validateLimit(requestedLimit);
        StoryCursor cursor = storyCursorCodec.decode(encodedCursor);

        List<Story> stories = new ArrayList<>(storyMapper.findByUser(
                userId,
                cursor == null ? null : cursor.getStoryId(),
                limit + 1));

        boolean hasNext = stories.size() > limit;
        if (hasNext) {
            stories.remove(stories.size() - 1);
        }

        List<StoryResponse> items = stories.stream()
                .map(story -> new StoryResponse(story, resolveRenderedUrl(story)))
                .toList();

        String nextCursor = hasNext
                ? storyCursorCodec.encode(createCursor(stories.get(stories.size() - 1)))
                : null;

        return new StoryListResponse(items, nextCursor);
    }

    // 본인 소유 스토리 단건을 조회한다.
    public StoryResponse getStory(Long userId, Long storyId) {
        Story story = findOwnedStory(userId, storyId);
        return new StoryResponse(story, resolveRenderedUrl(story));
    }

    // 본인 소유 스토리를 삭제한다.
    @Transactional
    public void deleteStory(Long userId, Long storyId) {
        Story story = findOwnedStory(userId, storyId);
        storyMapper.delete(story.getId());
    }

    // 스토리를 조회하고 본인 소유가 아니면 존재하지 않는 것으로 처리한다.
    private Story findOwnedStory(Long userId, Long storyId) {
        Story story = storyMapper.findById(storyId);
        if (story == null || !story.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.STORY_NOT_FOUND);
        }
        return story;
    }

    // story.rendered_url에는 S3 key가 저장됨 → 응답 시 presigned URL로 변환
    private String resolveRenderedUrl(Story story) {
        String key = story.getRenderedUrl();
        return key != null ? photoStorage.toUrl(key) : null;
    }

    // 스토리 목록 페이지 크기가 허용 범위인지 검증한다.
    private int validateLimit(Integer requestedLimit) {
        int limit = requestedLimit == null ? DEFAULT_LIMIT : requestedLimit;
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return limit;
    }

    // 마지막 스토리 ID로 다음 페이지 커서를 만든다.
    private StoryCursor createCursor(Story story) {
        StoryCursor cursor = new StoryCursor();
        cursor.setStoryId(story.getId());
        return cursor;
    }
}
