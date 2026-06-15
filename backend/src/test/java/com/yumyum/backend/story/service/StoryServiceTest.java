package com.yumyum.backend.story.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.meal.domain.MealEntry;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StoryServiceTest {

    @Mock StoryMapper storyMapper;
    @Mock StoryCursorCodec storyCursorCodec;
    @Mock MealService mealService;
    @Mock PhotoStorage photoStorage;
    @Mock StoryRenderService storyRenderService;
    @InjectMocks StoryService storyService;

    // 사진이 있는 끼니만 스토리 소재로 반환한다.
    @Test
    @DisplayName("스토리 사진 소재 조회 — 사진이 있는 끼니만 반환")
    void getPhotoSources_onlyWithPhoto() {
        LocalDate date = LocalDate.of(2026, 6, 14);
        when(mealService.getMeals(3L, date)).thenReturn(List.of(
                mealSummary(1L, "breakfast", "https://photo/1.jpg"),
                mealSummary(2L, "lunch", null)));

        List<PhotoSourceResponse> result = storyService.getPhotoSources(3L, date);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getMealEntryId()).isEqualTo(1L);
        assertThat(result.get(0).getPhotoUrl()).isEqualTo("https://photo/1.jpg");
    }

    // 스토리가 없으면 빈 목록과 다음 커서 없음을 반환한다.
    @Test
    @DisplayName("내 스토리 목록 조회 — 다음 페이지 없음")
    void getMyStories_basic() {
        when(storyCursorCodec.decode(null)).thenReturn(null);
        when(storyMapper.findByUser(3L, null, 21))
                .thenReturn(List.of(story(2L, "rendering", null), story(1L, "done", "stories/1.png")));
        when(photoStorage.toUrl("stories/1.png")).thenReturn("https://cdn/stories/1.png");

        StoryListResponse result = storyService.getMyStories(3L, null, 20);

        assertThat(result.getItems()).hasSize(2);
        assertThat(result.getItems().get(0).getStatus()).isEqualTo("rendering");
        assertThat(result.getItems().get(0).getRenderedUrl()).isNull();
        assertThat(result.getItems().get(1).getRenderedUrl()).isEqualTo("https://cdn/stories/1.png");
        assertThat(result.getNextCursor()).isNull();
    }

    // 조회 결과가 limit을 초과하면 마지막 스토리로 다음 커서를 만든다.
    @Test
    @DisplayName("내 스토리 목록 조회 — 다음 페이지 커서 생성")
    void getMyStories_hasNext() {
        when(storyCursorCodec.decode(null)).thenReturn(null);
        when(storyMapper.findByUser(3L, null, 3))
                .thenReturn(List.of(story(3L, "done", null), story(2L, "done", null), story(1L, "done", null)));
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
    @DisplayName("내 스토리 목록 조회 — limit 범위 초과 → INVALID_INPUT")
    void getMyStories_invalidLimit() {
        assertInvalidInput(() -> storyService.getMyStories(3L, null, 0));
        assertInvalidInput(() -> storyService.getMyStories(3L, null, 101));

        verifyNoInteractions(storyMapper);
    }

    // 본인 소유 스토리를 조회한다.
    @Test
    @DisplayName("스토리 단건 조회 성공")
    void getStory_success() {
        when(storyMapper.findById(1L)).thenReturn(story(1L, "done", "stories/1.png"));
        when(photoStorage.toUrl("stories/1.png")).thenReturn("https://cdn/stories/1.png");

        StoryResponse result = storyService.getStory(3L, 1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getRenderedUrl()).isEqualTo("https://cdn/stories/1.png");
    }

    // 존재하지 않는 스토리 조회는 거부된다.
    @Test
    @DisplayName("스토리 단건 조회 — 스토리 없음 → STORY_NOT_FOUND")
    void getStory_notFound() {
        when(storyMapper.findById(1L)).thenReturn(null);

        assertStoryNotFound(() -> storyService.getStory(3L, 1L));
    }

    // 다른 사용자의 스토리는 존재하지 않는 것처럼 처리한다.
    @Test
    @DisplayName("스토리 단건 조회 — 다른 사용자 소유 → STORY_NOT_FOUND")
    void getStory_notOwner() {
        when(storyMapper.findById(1L)).thenReturn(story(1L, "done", null));

        assertStoryNotFound(() -> storyService.getStory(99L, 1L));
    }

    // 본인 소유 스토리를 삭제한다.
    @Test
    @DisplayName("스토리 삭제 성공")
    void deleteStory_success() {
        when(storyMapper.findById(1L)).thenReturn(story(1L, "done", null));

        storyService.deleteStory(3L, 1L);

        verify(storyMapper).delete(1L);
    }

    // 존재하지 않는 스토리 삭제는 거부된다.
    @Test
    @DisplayName("스토리 삭제 — 스토리 없음 → STORY_NOT_FOUND")
    void deleteStory_notFound() {
        when(storyMapper.findById(1L)).thenReturn(null);

        assertStoryNotFound(() -> storyService.deleteStory(3L, 1L));

        verify(storyMapper, never()).delete(any());
    }

    // 끼니 사진으로 스토리 렌더를 시작하고 rendering 상태를 즉시 반환한다.
    @Test
    @DisplayName("스토리 생성 — 렌더 시작 후 rendering 반환")
    void createStory_success() {
        LocalDate date = LocalDate.of(2026, 6, 14);
        when(mealService.getMeals(3L, date)).thenReturn(List.of(
                mealSummary(1L, "breakfast", "https://photo/1.jpg"),
                mealSummary(2L, "lunch", "https://photo/2.jpg")));
        doAnswer(inv -> {
            inv.getArgument(0, Story.class).setId(10L);
            return null;
        }).when(storyMapper).insert(any(Story.class));

        StoryCreateResponse result = storyService.createStory(3L, createRequest("today", List.of(1L, 2L), date));

        assertThat(result.getStoryId()).isEqualTo(10L);
        assertThat(result.getStatus()).isEqualTo("rendering");

        ArgumentCaptor<Story> storyCaptor = ArgumentCaptor.forClass(Story.class);
        verify(storyMapper).insert(storyCaptor.capture());
        assertThat(storyCaptor.getValue().getUserId()).isEqualTo(3L);
        assertThat(storyCaptor.getValue().getKind()).isEqualTo("today");
        assertThat(storyCaptor.getValue().getStatus()).isEqualTo("rendering");

        verify(storyRenderService).render(10L, List.of("https://photo/1.jpg", "https://photo/2.jpg"));
    }

    // today/weekly 외의 kind는 거부한다.
    @Test
    @DisplayName("스토리 생성 — 잘못된 kind → INVALID_INPUT")
    void createStory_invalidKind() {
        assertInvalidInput(() -> storyService.createStory(3L,
                createRequest("monthly", List.of(1L), LocalDate.of(2026, 6, 14))));

        verifyNoInteractions(mealService, storyMapper, storyRenderService);
    }

    // 해당 날짜의 본인 소유 사진이 아닌 photo_id는 거부한다.
    @Test
    @DisplayName("스토리 생성 — 소재에 없는 사진 → INVALID_INPUT")
    void createStory_photoNotFound() {
        LocalDate date = LocalDate.of(2026, 6, 14);
        when(mealService.getMeals(3L, date)).thenReturn(List.of(
                mealSummary(1L, "breakfast", "https://photo/1.jpg")));

        assertInvalidInput(() -> storyService.createStory(3L,
                createRequest("today", List.of(1L, 99L), date)));

        verify(storyMapper, never()).insert(any());
        verifyNoInteractions(storyRenderService);
    }

    // done이면 rendered_url을 presigned URL로 함께 반환한다.
    @Test
    @DisplayName("스토리 상태 조회 — done이면 rendered_url 포함")
    void getStoryStatus_done() {
        when(storyMapper.findById(1L)).thenReturn(story(1L, "done", "stories/1.png"));
        when(photoStorage.toUrl("stories/1.png")).thenReturn("https://cdn/stories/1.png");

        StoryStatusResponse result = storyService.getStoryStatus(3L, 1L);

        assertThat(result.getStatus()).isEqualTo("done");
        assertThat(result.getRenderedUrl()).isEqualTo("https://cdn/stories/1.png");
    }

    // 렌더 중이면 rendered_url 없이 상태만 반환한다.
    @Test
    @DisplayName("스토리 상태 조회 — rendering이면 rendered_url 없음")
    void getStoryStatus_rendering() {
        when(storyMapper.findById(1L)).thenReturn(story(1L, "rendering", null));

        StoryStatusResponse result = storyService.getStoryStatus(3L, 1L);

        assertThat(result.getStatus()).isEqualTo("rendering");
        assertThat(result.getRenderedUrl()).isNull();
    }

    // 존재하지 않는 스토리 상태 조회는 거부된다.
    @Test
    @DisplayName("스토리 상태 조회 — 스토리 없음 → STORY_NOT_FOUND")
    void getStoryStatus_notFound() {
        when(storyMapper.findById(1L)).thenReturn(null);

        assertStoryNotFound(() -> storyService.getStoryStatus(3L, 1L));
    }

    private StoryCreateRequest createRequest(String kind, List<Long> photoIds, LocalDate date) {
        StoryCreateRequest request = new StoryCreateRequest();
        request.setKind(kind);
        request.setPhotoIds(photoIds);
        request.setDate(date);
        return request;
    }

    private MealSummaryResponse mealSummary(Long id, String slot, String photoUrl) {
        MealEntry entry = new MealEntry();
        entry.setId(id);
        entry.setSlot(slot);
        entry.setEatenAt(LocalDateTime.of(2026, 6, 14, 12, 0));
        return new MealSummaryResponse(entry, photoUrl);
    }

    private Story story(Long id, String status, String renderedUrl) {
        Story story = new Story();
        story.setId(id);
        story.setUserId(3L);
        story.setKind("today");
        story.setStatus(status);
        story.setRenderedUrl(renderedUrl);
        story.setCreatedAt(LocalDateTime.of(2026, 6, 10, 12, 0));
        return story;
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
