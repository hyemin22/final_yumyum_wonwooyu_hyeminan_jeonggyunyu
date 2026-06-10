package com.yumyum.backend.recipe.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recipe.dto.TagListResponse;
import com.yumyum.backend.recipe.mapper.TagMapper;
import com.yumyum.backend.recipe.query.TagCount;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TagServiceTest {

    @Mock TagMapper tagMapper;
    @InjectMocks TagService tagService;

    // 인기 태그 기본 개수 8개를 조회하고 응답 DTO로 변환한다
    @Test
    @DisplayName("인기 태그 기본 조회 — limit 8")
    void getPopularTags_기본조회() {
        TagCount tag = tag(1L, "한식", 320L);
        when(tagMapper.findPopularTags(8))
                .thenReturn(List.of(tag));

        TagListResponse result = tagService.getPopularTags(null);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getName())
                .isEqualTo("한식");
        assertThat(result.getItems().get(0).getRecipeCount())
                .isEqualTo(320L);
        verify(tagMapper).findPopularTags(8);
    }

    // 요청한 인기 태그 개수를 매퍼에 전달한다
    @Test
    @DisplayName("인기 태그 limit 전달")
    void getPopularTags_limit전달() {
        when(tagMapper.findPopularTags(15))
                .thenReturn(List.of());

        tagService.getPopularTags(15);

        verify(tagMapper).findPopularTags(15);
    }

    // 인기 태그 개수는 1개 이상이어야 한다
    @Test
    @DisplayName("인기 태그 limit 0 → INVALID_INPUT")
    void getPopularTags_limit최솟값미만() {
        assertInvalidInput(() -> tagService.getPopularTags(0));

        verifyNoInteractions(tagMapper);
    }

    // 인기 태그 개수는 최대 15개까지만 허용한다
    @Test
    @DisplayName("인기 태그 limit 15 초과 → INVALID_INPUT")
    void getPopularTags_limit초과() {
        assertInvalidInput(() -> tagService.getPopularTags(16));

        verifyNoInteractions(tagMapper);
    }

    private TagCount tag(Long id, String name, Long recipeCount) {
        TagCount tag = new TagCount();
        tag.setId(id);
        tag.setName(name);
        tag.setRecipeCount(recipeCount);
        return tag;
    }

    private void assertInvalidInput(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }
}
