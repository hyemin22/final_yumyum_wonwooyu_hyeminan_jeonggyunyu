package com.yumyum.backend.meal.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.dto.MealPhotoListResponse;
import com.yumyum.backend.meal.mapper.MealEntryMapper;
import com.yumyum.backend.meal.query.MealPhotoListQuery;
import com.yumyum.backend.meal.support.MealPhotoCursor;
import com.yumyum.backend.meal.support.MealPhotoCursorCodec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MyPhotoServiceTest {

    @Mock MealEntryMapper mealEntryMapper;
    @Mock PhotoStorage photoStorage;
    @Mock MealPhotoCursorCodec mealPhotoCursorCodec;
    @InjectMocks MyPhotoService myPhotoService;

    // 기본 조건은 사용자 id로 limit보다 한 건 더 조회하고, 빈 결과면 presigned 변환을 하지 않는다.
    @Test
    @DisplayName("내 사진 목록 기본 조회")
    void getMyPhotos_defaultCondition() {
        when(mealEntryMapper.findPhotosByUser(any())).thenReturn(List.of());

        MealPhotoListResponse result =
                myPhotoService.getMyPhotos(3L, null, null);

        ArgumentCaptor<MealPhotoListQuery> captor =
                ArgumentCaptor.forClass(MealPhotoListQuery.class);
        verify(mealEntryMapper).findPhotosByUser(captor.capture());

        assertThat(captor.getValue().getUserId()).isEqualTo(3L);
        assertThat(captor.getValue().getLimit()).isEqualTo(21);
        assertThat(captor.getValue().getCursor()).isNull();
        assertThat(result.getItems()).isEmpty();
        assertThat(result.getNextCursor()).isNull();
        verifyNoInteractions(photoStorage);
    }

    // photo_url(S3 key)을 presigned URL로 변환해 내려준다.
    @Test
    @DisplayName("내 사진 목록 presigned URL 변환")
    void getMyPhotos_mapsPresignedUrl() {
        when(mealEntryMapper.findPhotosByUser(any()))
                .thenReturn(List.of(entry(1L, "meals/m1.jpg")));
        when(photoStorage.toUrl("meals/m1.jpg"))
                .thenReturn("https://s3/presigned/m1");

        MealPhotoListResponse result =
                myPhotoService.getMyPhotos(3L, null, 24);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getPhotoUrl())
                .isEqualTo("https://s3/presigned/m1");
        assertThat(result.getItems().get(0).getStatus()).isEqualTo("done");
    }

    // 초과 조회분을 제거하고 마지막 노출 항목의 (eatenAt, id)로 다음 커서를 만든다.
    @Test
    @DisplayName("내 사진 목록 다음 커서 생성")
    void getMyPhotos_hasNextPage() {
        MealEntry first = entry(5L, "meals/m5.jpg");
        MealEntry second = entry(4L, "meals/m4.jpg");
        MealEntry extra = entry(3L, "meals/m3.jpg");
        when(mealEntryMapper.findPhotosByUser(any()))
                .thenReturn(List.of(first, second, extra));
        when(photoStorage.toUrl(any())).thenReturn("https://s3/x");
        when(mealPhotoCursorCodec.encode(any())).thenReturn("next-cursor");

        MealPhotoListResponse result =
                myPhotoService.getMyPhotos(3L, null, 2);

        assertThat(result.getItems()).hasSize(2);
        assertThat(result.getNextCursor()).isEqualTo("next-cursor");

        ArgumentCaptor<MealPhotoCursor> captor =
                ArgumentCaptor.forClass(MealPhotoCursor.class);
        verify(mealPhotoCursorCodec).encode(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(4L);
        assertThat(captor.getValue().getEatenAt()).isEqualTo(second.getEatenAt());
    }

    // 페이지 크기는 1 이상 100 이하만 허용한다.
    @Test
    @DisplayName("내 사진 목록 limit 초과 → INVALID_INPUT")
    void getMyPhotos_invalidLimit() {
        assertInvalidInput(() ->
                myPhotoService.getMyPhotos(3L, null, 101));
        verifyNoInteractions(mealEntryMapper);
    }

    // 필드 누락 커서는 첫 페이지 반복 조회를 막기 위해 거부한다.
    @Test
    @DisplayName("내 사진 목록 커서 기준값 누락 → INVALID_INPUT")
    void getMyPhotos_invalidCursor() {
        MealPhotoCursor cursor = new MealPhotoCursor();
        cursor.setId(1L); // eatenAt 누락
        when(mealPhotoCursorCodec.decode("cursor")).thenReturn(cursor);

        assertInvalidInput(() ->
                myPhotoService.getMyPhotos(3L, "cursor", 24));
        verify(mealEntryMapper, never()).findPhotosByUser(any());
    }

    // 개수 조회는 매퍼 결과를 그대로 반환한다.
    @Test
    @DisplayName("내 사진 개수 조회")
    void countMyPhotos_delegates() {
        when(mealEntryMapper.countPhotosByUser(3L)).thenReturn(12L);
        assertThat(myPhotoService.countMyPhotos(3L)).isEqualTo(12L);
    }

    private MealEntry entry(Long id, String photoKey) {
        MealEntry entry = new MealEntry();
        entry.setId(id);
        entry.setUserId(3L);
        entry.setEatenAt(LocalDateTime.of(2026, 6, 14, 12, 0).plusSeconds(id));
        entry.setSlot("lunch");
        entry.setPhotoUrl(photoKey);
        entry.setStatus("done");
        entry.setKcal(400);
        return entry;
    }

    private void assertInvalidInput(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }
}
