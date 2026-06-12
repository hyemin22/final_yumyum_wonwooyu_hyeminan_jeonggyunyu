package com.yumyum.backend.recipe.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class Base64JsonCursorCodecTest {

    private Base64JsonCursorCodec cursorCodec;

    // Java 시간 타입을 지원하는 실제 ObjectMapper로 공통 Codec을 구성한다.
    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = JsonMapper.builder()
                .findAndAddModules()
                .build();
        cursorCodec = new Base64JsonCursorCodec(objectMapper);
    }

    // 레시피 커서를 URL-safe Base64로 변환하고 동일한 값으로 복원한다.
    @Test
    @DisplayName("레시피 커서 인코딩·디코딩")
    void encodeAndDecode_recipeCursor() {
        RecipeCursor cursor = new RecipeCursor();
        cursor.setSort("latest");
        cursor.setId(10L);
        cursor.setCreatedAt(LocalDateTime.of(
                2026, 6, 10, 12, 30));

        String encoded = cursorCodec.encode(
                cursor,
                "레시피 커서를 생성할 수 없습니다");
        RecipeCursor decoded = cursorCodec.decode(
                encoded,
                RecipeCursor.class);

        assertThat(decoded.getSort()).isEqualTo("latest");
        assertThat(decoded.getId()).isEqualTo(10L);
        assertThat(decoded.getCreatedAt())
                .isEqualTo(cursor.getCreatedAt());
    }

    // 저장 목록 커서를 URL-safe Base64로 변환하고 동일한 값으로 복원한다.
    @Test
    @DisplayName("저장 목록 커서 인코딩·디코딩")
    void encodeAndDecode_savedRecipeCursor() {
        SavedRecipeCursor cursor = new SavedRecipeCursor();
        cursor.setSort("recent");
        cursor.setRecipeId(20L);
        cursor.setSavedAt(LocalDateTime.of(
                2026, 6, 11, 14, 0));

        String encoded = cursorCodec.encode(
                cursor,
                "저장 목록 커서를 생성할 수 없습니다");
        SavedRecipeCursor decoded = cursorCodec.decode(
                encoded,
                SavedRecipeCursor.class);

        assertThat(decoded.getSort()).isEqualTo("recent");
        assertThat(decoded.getRecipeId()).isEqualTo(20L);
        assertThat(decoded.getSavedAt())
                .isEqualTo(cursor.getSavedAt());
    }

    // 생성된 커서가 URL-safe Base64이며 패딩을 포함하지 않는지 확인한다.
    @Test
    @DisplayName("URL-safe Base64 형식 유지")
    void encode_urlSafeWithoutPadding() {
        RecipeCursor cursor = new RecipeCursor();
        cursor.setSort("popular");
        cursor.setId(1L);
        cursor.setSaveCount(10);

        String encoded = cursorCodec.encode(cursor, "오류");

        assertThat(encoded).doesNotContain("+", "/", "=");
        assertThatCode(() ->
                Base64.getUrlDecoder().decode(encoded))
                .doesNotThrowAnyException();
    }

    // 비어 있는 커서는 조회 조건이 없는 값으로 처리한다.
    @Test
    @DisplayName("빈 커서 디코딩 → null")
    void decode_blankCursor_returnsNull() {
        assertThat(cursorCodec.decode(
                null, RecipeCursor.class)).isNull();
        assertThat(cursorCodec.decode(
                "  ", RecipeCursor.class)).isNull();
    }

    // Base64 또는 JSON 형식이 잘못된 커서는 공통 입력 오류로 처리한다.
    @Test
    @DisplayName("잘못된 커서 → INVALID_INPUT")
    void decode_invalidCursor() {
        assertThatThrownBy(() ->
                cursorCodec.decode(
                        "invalid-cursor",
                        RecipeCursor.class))
                .isInstanceOf(BusinessException.class)
                .extracting(e ->
                        ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }
}
