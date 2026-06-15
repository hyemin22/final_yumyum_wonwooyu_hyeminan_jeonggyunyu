package com.yumyum.backend.story.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.meal.dto.MealSummaryResponse;
import com.yumyum.backend.meal.service.MealService;
import com.yumyum.backend.story.domain.Story;
import com.yumyum.backend.story.dto.PhotoSourceResponse;
import com.yumyum.backend.story.dto.StoryCreateRequest;
import com.yumyum.backend.story.dto.StoryCreateResponse;
import com.yumyum.backend.story.dto.StoryListResponse;
import com.yumyum.backend.story.dto.StoryResponse;
import com.yumyum.backend.story.dto.StoryStatusResponse;
import com.yumyum.backend.story.mapper.StoryMapper;
import com.yumyum.backend.story.support.StoryCursor;
import com.yumyum.backend.story.support.StoryCursorCodec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
    private final StoryRenderService storyRenderService;

    // 지정한 날짜의 끼니 사진들로 스토리 렌더를 시작하고, 렌더 상태를 즉시 반환한다.
    @Transactional
    public StoryCreateResponse createStory(Long userId, StoryCreateRequest request) {
        validateKind(request.getKind());
        List<String> photoUrls = resolvePhotoUrls(userId, request.getDate(), request.getPhotoIds());

        Story story = new Story();
        story.setUserId(userId);
        story.setKind(request.getKind());
        story.setStatus("rendering");
        storyMapper.insert(story);

        // INSERT 커밋 후 비동기 렌더 시작 — 커밋 전에 시작하면 별도 트랜잭션에서 이 행을 못 찾음
        Long storyId = story.getId();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    storyRenderService.render(storyId, photoUrls);
                }
            });
        } else {
            storyRenderService.render(storyId, photoUrls);
        }

        return new StoryCreateResponse(storyId, "rendering");
    }

    // 본인 소유 스토리의 렌더 상태를 폴링용으로 조회한다. (done일 때 rendered_url 포함)
    public StoryStatusResponse getStoryStatus(Long userId, Long storyId) {
        Story story = findOwnedStory(userId, storyId);
        return new StoryStatusResponse(story.getStatus(), resolveRenderedUrl(story));
    }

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

    // kind는 today/weekly만 허용한다.
    private void validateKind(String kind) {
        if (!"today".equals(kind) && !"weekly".equals(kind)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    // photo_ids(=meal_entry_id)가 해당 날짜의 본인 소유·사진 있는 끼니인지 검증하고 presigned URL로 변환한다.
    private List<String> resolvePhotoUrls(Long userId, LocalDate date, List<Long> photoIds) {
        Map<Long, String> photoUrlByMealId = mealService.getMeals(userId, date).stream()
                .filter(meal -> meal.getPhotoUrl() != null)
                .collect(Collectors.toMap(MealSummaryResponse::getId, MealSummaryResponse::getPhotoUrl));

        List<String> photoUrls = new ArrayList<>();
        for (Long photoId : photoIds) {
            String url = photoUrlByMealId.get(photoId);
            if (url == null) {
                throw new BusinessException(ErrorCode.INVALID_INPUT);
            }
            photoUrls.add(url);
        }
        return photoUrls;
    }

    // 마지막 스토리 ID로 다음 페이지 커서를 만든다.
    private StoryCursor createCursor(Story story) {
        StoryCursor cursor = new StoryCursor();
        cursor.setStoryId(story.getId());
        return cursor;
    }
}
