package com.yumyum.backend.story.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.meal.dto.MealSummaryResponse;
import com.yumyum.backend.meal.service.MealService;
import com.yumyum.backend.story.domain.Story;
import com.yumyum.backend.story.domain.StoryMeal;
import com.yumyum.backend.story.dto.PhotoSourceResponse;
import com.yumyum.backend.story.dto.StoryCreateRequest;
import com.yumyum.backend.story.dto.StoryListResponse;
import com.yumyum.backend.story.dto.StoryPhotoResponse;
import com.yumyum.backend.story.dto.StoryResponse;
import com.yumyum.backend.story.mapper.StoryMapper;
import com.yumyum.backend.story.query.StoryPhotoRow;
import com.yumyum.backend.story.support.StoryCursor;
import com.yumyum.backend.story.support.StoryCursorCodec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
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

    // 지정한 날짜에 분석완료(done)·사진 있는 끼니를 스토리 소재로 조회한다.
    public List<PhotoSourceResponse> getPhotoSources(Long userId, LocalDate date) {
        return mealService.getMeals(userId, date).stream()
                .filter(StoryService::isUsableSource)
                .map(PhotoSourceResponse::new)
                .toList();
    }

    // 선택한 끼니로 스토리를 생성한다.
    // 합계(kcal·탄단지)는 생성 시점 스냅샷으로 고정하고, story + story_meal 저장을 단일 트랜잭션으로 처리한다.
    @Transactional
    public StoryResponse createStory(Long userId, StoryCreateRequest request) {
        validateKind(request.getKind());
        List<MealSummaryResponse> meals = resolveSelectedMeals(userId, request.getDate(), request.getPhotoIds());

        Story story = new Story();
        story.setUserId(userId);
        story.setKind(request.getKind());
        story.setStoryDate(request.getDate());
        story.setCreatedAt(LocalDateTime.now());
        applyNutritionSnapshot(story, meals);
        storyMapper.insert(story);

        List<StoryMeal> items = new ArrayList<>();
        List<StoryPhotoResponse> photos = new ArrayList<>();
        for (int i = 0; i < meals.size(); i++) {
            MealSummaryResponse meal = meals.get(i);
            items.add(new StoryMeal(meal.getId(), i));
            // getMeals가 이미 presigned URL을 내려주므로 그대로 사용
            photos.add(new StoryPhotoResponse(meal.getId(), meal.getPhotoUrl(), i));
        }
        storyMapper.insertStoryMeals(story.getId(), items);

        return new StoryResponse(story, photos);
    }

    // 로그인 사용자의 스토리 목록을 최신순으로 페이지네이션 조회한다.
    public StoryListResponse getMyStories(Long userId, String encodedCursor, Integer requestedLimit) {
        int limit = validateLimit(requestedLimit);
        Long cursorId = resolveCursorStoryId(storyCursorCodec.decode(encodedCursor));

        List<Story> stories = new ArrayList<>(storyMapper.findByUser(userId, cursorId, limit + 1));
        boolean hasNext = stories.size() > limit;
        if (hasNext) {
            stories.remove(stories.size() - 1);
        }

        Map<Long, List<StoryPhotoResponse>> photosByStory = loadPhotos(
                stories.stream().map(Story::getId).toList());

        List<StoryResponse> items = stories.stream()
                .map(story -> new StoryResponse(story, photosByStory.getOrDefault(story.getId(), List.of())))
                .toList();

        String nextCursor = hasNext
                ? storyCursorCodec.encode(createCursor(stories.get(stories.size() - 1)))
                : null;

        return new StoryListResponse(items, nextCursor);
    }

    // 사용자의 스토리 총 개수를 조회한다(마이 요약용).
    public long countMyStories(Long userId) {
        return storyMapper.countByUser(userId);
    }

    // 본인 소유 스토리 단건을 조회한다.
    public StoryResponse getStory(Long userId, Long storyId) {
        Story story = findOwnedStory(userId, storyId);
        List<StoryPhotoResponse> photos = loadPhotos(List.of(story.getId()))
                .getOrDefault(story.getId(), List.of());
        return new StoryResponse(story, photos);
    }

    // 본인 소유 스토리를 삭제한다. (story_meal은 FK CASCADE로 함께 제거 — S3 정리 불필요)
    @Transactional
    public void deleteStory(Long userId, Long storyId) {
        Story story = findOwnedStory(userId, storyId);
        storyMapper.delete(story.getId());
    }

    // ---- helpers ----

    private static boolean isUsableSource(MealSummaryResponse meal) {
        return meal.getPhotoUrl() != null && "done".equals(meal.getStatus());
    }

    // 선택 끼니의 영양을 합산해 스토리에 스냅샷으로 박는다. (분석완료 끼니지만 값 누락은 0으로 방어)
    private void applyNutritionSnapshot(Story story, List<MealSummaryResponse> meals) {
        int kcal = 0;
        double carb = 0;
        double protein = 0;
        double fat = 0;
        for (MealSummaryResponse meal : meals) {
            if (meal.getKcal() != null) kcal += meal.getKcal();
            if (meal.getCarbG() != null) carb += meal.getCarbG();
            if (meal.getProteinG() != null) protein += meal.getProteinG();
            if (meal.getFatG() != null) fat += meal.getFatG();
        }
        story.setTotalKcal(kcal);
        story.setCarbG((float) carb);
        story.setProteinG((float) protein);
        story.setFatG((float) fat);
    }

    // photo_ids(=meal_entry_id)가 해당 날짜의 본인 소유·분석완료·사진 있는 끼니인지 검증하고 선택 순서대로 반환한다.
    // 같은 끼니를 중복 선택하면 거부한다.
    private List<MealSummaryResponse> resolveSelectedMeals(Long userId, LocalDate date, List<Long> photoIds) {
        if (new HashSet<>(photoIds).size() != photoIds.size()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        Map<Long, MealSummaryResponse> byId = mealService.getMeals(userId, date).stream()
                .filter(StoryService::isUsableSource)
                .collect(Collectors.toMap(MealSummaryResponse::getId, meal -> meal));

        List<MealSummaryResponse> selected = new ArrayList<>();
        for (Long photoId : photoIds) {
            MealSummaryResponse meal = byId.get(photoId);
            if (meal == null) {
                throw new BusinessException(ErrorCode.INVALID_INPUT);
            }
            selected.add(meal);
        }
        return selected;
    }

    // 여러 스토리의 사진을 한 번에 조회해 스토리별 순서 리스트로 묶는다. (presigned URL 변환, N+1 방지)
    private Map<Long, List<StoryPhotoResponse>> loadPhotos(List<Long> storyIds) {
        if (storyIds.isEmpty()) {
            return Map.of();
        }
        return storyMapper.findPhotosByStoryIds(storyIds).stream()
                .collect(Collectors.groupingBy(
                        StoryPhotoRow::getStoryId,
                        LinkedHashMap::new,
                        Collectors.mapping(this::toPhotoResponse, Collectors.toList())));
    }

    // story.rendered 이미지가 아니라, 끼니 photo_url(S3 key)을 presigned URL로 변환해 내려준다.
    private StoryPhotoResponse toPhotoResponse(StoryPhotoRow row) {
        return new StoryPhotoResponse(row.getMealEntryId(), photoStorage.toUrl(row.getPhotoKey()), row.getOrderIdx());
    }

    // 스토리를 조회하고 본인 소유가 아니면 존재하지 않는 것으로 처리한다.
    private Story findOwnedStory(Long userId, Long storyId) {
        Story story = storyMapper.findById(storyId);
        if (story == null || !story.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.STORY_NOT_FOUND);
        }
        return story;
    }

    private int validateLimit(Integer requestedLimit) {
        int limit = requestedLimit == null ? DEFAULT_LIMIT : requestedLimit;
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return limit;
    }

    private void validateKind(String kind) {
        if (!"today".equals(kind) && !"weekly".equals(kind)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    // 빈/storyId 없는(또는 0 이하) 커서는 첫 페이지 반복 조회를 막기 위해 거부한다.
    private Long resolveCursorStoryId(StoryCursor cursor) {
        if (cursor == null) {
            return null;
        }
        Long storyId = cursor.getStoryId();
        if (storyId == null || storyId <= 0) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return storyId;
    }

    private StoryCursor createCursor(Story story) {
        StoryCursor cursor = new StoryCursor();
        cursor.setStoryId(story.getId());
        return cursor;
    }
}
