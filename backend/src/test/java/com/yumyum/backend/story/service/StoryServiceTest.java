package com.yumyum.backend.story.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.dto.MealSummaryResponse;
import com.yumyum.backend.meal.service.MealService;
import com.yumyum.backend.story.domain.Story;
import com.yumyum.backend.story.domain.StoryMeal;
import com.yumyum.backend.story.dto.PhotoSourceResponse;
import com.yumyum.backend.story.dto.StoryCreateRequest;
import com.yumyum.backend.story.dto.StoryListResponse;
import com.yumyum.backend.story.dto.StoryResponse;
import com.yumyum.backend.story.mapper.StoryMapper;
import com.yumyum.backend.story.query.StoryPhotoRow;
import com.yumyum.backend.story.support.StoryCursor;
import com.yumyum.backend.story.support.StoryCursorCodec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StoryServiceTest {

    @Mock StoryMapper storyMapper;
    @Mock StoryCursorCodec storyCursorCodec;
    @Mock MealService mealService;
    @Mock PhotoStorage photoStorage;
    @InjectMocks StoryService storyService;

    private static final LocalDate DATE = LocalDate.of(2026, 6, 14);

    // 분석완료(done)이고 사진이 있는 끼니만 소재로 반환한다.
    @Test
    @DisplayName("사진 소재 조회 — 분석완료·사진 있는 끼니만 (영양 포함)")
    void getPhotoSources_onlyDoneWithPhoto() {
        when(mealService.getMeals(3L, DATE)).thenReturn(List.of(
                meal(1L, "done", "https://p/1.jpg", 400, 40f, 20f, 10f),
                meal(2L, "analyzing", "https://p/2.jpg", null, null, null, null), // 분석중 제외
                meal(3L, "done", null, 300, 30f, 10f, 5f)));                       // 사진없음 제외

        List<PhotoSourceResponse> result = storyService.getPhotoSources(3L, DATE);

        assertThat(result).extracting(PhotoSourceResponse::getMealEntryId).containsExactly(1L);
        assertThat(result.get(0).getKcal()).isEqualTo(400);
        assertThat(result.get(0).getPhotoUrl()).isEqualTo("https://p/1.jpg");
    }

    // 선택 끼니의 영양을 합산해 스냅샷으로 저장하고 story + story_meal을 순서대로 기록한다.
    @Test
    @DisplayName("스토리 생성 — 합계 스냅샷 저장 + story_meal 순서 기록")
    void createStory_success() {
        when(mealService.getMeals(3L, DATE)).thenReturn(List.of(
                meal(1L, "done", "https://p/1.jpg", 400, 40f, 20f, 10f),
                meal(2L, "done", "https://p/2.jpg", 240, 30f, 10f, 5f)));
        doAnswer(inv -> {
            inv.getArgument(0, Story.class).setId(10L);
            return null;
        }).when(storyMapper).insert(any(Story.class));

        StoryResponse result = storyService.createStory(3L, request("today", List.of(2L, 1L)));

        // 응답: id + 합계 + 선택 순서대로 photos
        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getTotalKcal()).isEqualTo(640);
        assertThat(result.getCarbG()).isEqualTo(70f);
        assertThat(result.getPhotos()).extracting(p -> p.getMealEntryId()).containsExactly(2L, 1L);
        assertThat(result.getPhotos()).extracting(p -> p.getOrderIdx()).containsExactly(0, 1);

        // story 스냅샷 검증
        ArgumentCaptor<Story> storyCaptor = ArgumentCaptor.forClass(Story.class);
        verify(storyMapper).insert(storyCaptor.capture());
        Story saved = storyCaptor.getValue();
        assertThat(saved.getUserId()).isEqualTo(3L);
        assertThat(saved.getStoryDate()).isEqualTo(DATE);
        assertThat(saved.getTotalKcal()).isEqualTo(640);
        assertThat(saved.getProteinG()).isEqualTo(30f);

        // story_meal: 선택 순서(2,1) + order_idx(0,1)
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<StoryMeal>> itemsCaptor = ArgumentCaptor.forClass(List.class);
        verify(storyMapper).insertStoryMeals(eq(10L), itemsCaptor.capture());
        assertThat(itemsCaptor.getValue()).extracting(StoryMeal::getMealEntryId).containsExactly(2L, 1L);
        assertThat(itemsCaptor.getValue()).extracting(StoryMeal::getOrderIdx).containsExactly(0, 1);
    }

    // today/weekly 외의 kind는 거부하고 아무것도 저장하지 않는다.
    @Test
    @DisplayName("스토리 생성 — 잘못된 kind → INVALID_INPUT")
    void createStory_invalidKind() {
        assertInvalidInput(() -> storyService.createStory(3L, request("monthly", List.of(1L))));
        verifyNoInteractions(mealService, storyMapper);
    }

    // 분석완료·소유 소재에 없는 photo_id는 거부한다.
    @Test
    @DisplayName("스토리 생성 — 소재에 없는 사진 → INVALID_INPUT")
    void createStory_photoNotFound() {
        when(mealService.getMeals(3L, DATE)).thenReturn(List.of(
                meal(1L, "done", "https://p/1.jpg", 400, 40f, 20f, 10f)));

        assertInvalidInput(() -> storyService.createStory(3L, request("today", List.of(1L, 99L))));
        verify(storyMapper, never()).insert(any());
        verify(storyMapper, never()).insertStoryMeals(any(), any());
    }

    // 같은 끼니를 중복 선택하면 거부한다. (story_meal PK 충돌 전에 차단)
    @Test
    @DisplayName("스토리 생성 — 중복 photo_id → INVALID_INPUT")
    void createStory_duplicatePhotoIds() {
        assertInvalidInput(() -> storyService.createStory(3L, request("today", List.of(1L, 1L))));
        verify(storyMapper, never()).insert(any());
    }

    // 커서 없이 조회하면 사진을 묶어 최신순으로 반환하고 다음 페이지가 없다.
    @Test
    @DisplayName("내 스토리 목록 — 사진 묶음 + 다음 페이지 없음")
    void getMyStories_basic() {
        when(storyCursorCodec.decode(null)).thenReturn(null);
        when(storyMapper.findByUser(3L, null, 21)).thenReturn(List.of(story(2L), story(1L)));
        when(storyMapper.findPhotosByStoryIds(List.of(2L, 1L))).thenReturn(List.of(
                photoRow(2L, 20L, "stories/2.png", 0),
                photoRow(1L, 10L, "stories/1.png", 0)));
        when(photoStorage.toUrl("stories/2.png")).thenReturn("https://cdn/2.png");
        when(photoStorage.toUrl("stories/1.png")).thenReturn("https://cdn/1.png");

        StoryListResponse result = storyService.getMyStories(3L, null, 20);

        assertThat(result.getItems()).extracting(StoryResponse::getId).containsExactly(2L, 1L);
        assertThat(result.getItems().get(0).getPhotos().get(0).getPhotoUrl()).isEqualTo("https://cdn/2.png");
        assertThat(result.getNextCursor()).isNull();
    }

    // 결과가 limit을 초과하면 마지막 스토리로 다음 커서를 만든다.
    @Test
    @DisplayName("내 스토리 목록 — 다음 페이지 커서 생성")
    void getMyStories_hasNext() {
        when(storyCursorCodec.decode(null)).thenReturn(null);
        when(storyMapper.findByUser(3L, null, 3)).thenReturn(List.of(story(3L), story(2L), story(1L)));
        when(storyMapper.findPhotosByStoryIds(any())).thenReturn(List.of());
        when(storyCursorCodec.encode(any())).thenReturn("next-cursor");

        StoryListResponse result = storyService.getMyStories(3L, null, 2);

        assertThat(result.getItems()).hasSize(2);
        assertThat(result.getNextCursor()).isEqualTo("next-cursor");

        ArgumentCaptor<StoryCursor> captor = ArgumentCaptor.forClass(StoryCursor.class);
        verify(storyCursorCodec).encode(captor.capture());
        assertThat(captor.getValue().getStoryId()).isEqualTo(2L);
    }

    // 허용 범위를 벗어난 페이지 크기는 거부한다.
    @Test
    @DisplayName("내 스토리 목록 — limit 범위 초과 → INVALID_INPUT")
    void getMyStories_invalidLimit() {
        assertInvalidInput(() -> storyService.getMyStories(3L, null, 0));
        assertInvalidInput(() -> storyService.getMyStories(3L, null, 101));
        verifyNoInteractions(storyMapper);
    }

    // storyId가 없거나 0 이하인 커서는 거부한다. (첫 페이지 반복 조회 방지)
    @Test
    @DisplayName("내 스토리 목록 — 커서 storyId 없음/0 이하 → INVALID_INPUT")
    void getMyStories_invalidCursor() {
        StoryCursor empty = new StoryCursor();           // storyId == null
        StoryCursor zero = new StoryCursor();
        zero.setStoryId(0L);
        when(storyCursorCodec.decode("empty")).thenReturn(empty);
        when(storyCursorCodec.decode("zero")).thenReturn(zero);

        assertInvalidInput(() -> storyService.getMyStories(3L, "empty", 20));
        assertInvalidInput(() -> storyService.getMyStories(3L, "zero", 20));
        verifyNoInteractions(storyMapper);
    }

    // 본인 소유 스토리를 사진과 함께 조회한다.
    @Test
    @DisplayName("스토리 단건 조회 성공")
    void getStory_success() {
        when(storyMapper.findById(1L)).thenReturn(story(1L));
        when(storyMapper.findPhotosByStoryIds(List.of(1L)))
                .thenReturn(List.of(photoRow(1L, 10L, "stories/1.png", 0)));
        when(photoStorage.toUrl("stories/1.png")).thenReturn("https://cdn/1.png");

        StoryResponse result = storyService.getStory(3L, 1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getPhotos().get(0).getPhotoUrl()).isEqualTo("https://cdn/1.png");
    }

    @Test
    @DisplayName("스토리 단건 조회 — 없음 → STORY_NOT_FOUND")
    void getStory_notFound() {
        when(storyMapper.findById(1L)).thenReturn(null);
        assertStoryNotFound(() -> storyService.getStory(3L, 1L));
    }

    @Test
    @DisplayName("스토리 단건 조회 — 다른 사용자 → STORY_NOT_FOUND")
    void getStory_notOwner() {
        when(storyMapper.findById(1L)).thenReturn(story(1L));
        assertStoryNotFound(() -> storyService.getStory(99L, 1L));
    }

    @Test
    @DisplayName("스토리 삭제 성공")
    void deleteStory_success() {
        when(storyMapper.findById(1L)).thenReturn(story(1L));
        storyService.deleteStory(3L, 1L);
        verify(storyMapper).delete(1L);
    }

    @Test
    @DisplayName("스토리 삭제 — 없음 → STORY_NOT_FOUND")
    void deleteStory_notFound() {
        when(storyMapper.findById(1L)).thenReturn(null);
        assertStoryNotFound(() -> storyService.deleteStory(3L, 1L));
        verify(storyMapper, never()).delete(any());
    }

    // ---- helpers ----

    private StoryCreateRequest request(String kind, List<Long> photoIds) {
        StoryCreateRequest request = new StoryCreateRequest();
        request.setKind(kind);
        request.setPhotoIds(photoIds);
        request.setDate(DATE);
        return request;
    }

    private MealSummaryResponse meal(Long id, String status, String photoUrl,
                                     Integer kcal, Float carb, Float protein, Float fat) {
        MealEntry entry = new MealEntry();
        entry.setId(id);
        entry.setSlot("lunch");
        entry.setStatus(status);
        entry.setEatenAt(LocalDateTime.of(2026, 6, 14, 12, 0));
        entry.setKcal(kcal);
        entry.setCarbG(carb);
        entry.setProteinG(protein);
        entry.setFatG(fat);
        return new MealSummaryResponse(entry, photoUrl, List.of());
    }

    private Story story(Long id) {
        Story story = new Story();
        story.setId(id);
        story.setUserId(3L);
        story.setKind("today");
        story.setStoryDate(DATE);
        story.setTotalKcal(640);
        story.setCarbG(70f);
        story.setProteinG(30f);
        story.setFatG(15f);
        story.setCreatedAt(LocalDateTime.of(2026, 6, 14, 12, 0));
        return story;
    }

    private StoryPhotoRow photoRow(Long storyId, Long mealEntryId, String photoKey, int orderIdx) {
        StoryPhotoRow row = new StoryPhotoRow();
        row.setStoryId(storyId);
        row.setMealEntryId(mealEntryId);
        row.setPhotoKey(photoKey);
        row.setOrderIdx(orderIdx);
        return row;
    }

    private void assertInvalidInput(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    private void assertStoryNotFound(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.STORY_NOT_FOUND);
    }
}
