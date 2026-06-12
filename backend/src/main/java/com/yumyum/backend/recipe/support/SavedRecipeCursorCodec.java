package com.yumyum.backend.recipe.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Base64;

@Component
@RequiredArgsConstructor
public class SavedRecipeCursorCodec {

    private final ObjectMapper objectMapper;

    // 저장 목록의 정렬 기준값을 URL-safe Base64 커서로 변환한다.
    public String encode(SavedRecipeCursor cursor) {
        try {
            byte[] json = objectMapper.writeValueAsBytes(cursor);
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(json);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "저장 목록 커서를 생성할 수 없습니다", e);
        }
    }

    // 클라이언트가 전달한 저장 목록 커서를 조회 조건으로 복원한다.
    public SavedRecipeCursor decode(String encodedCursor) {
        if (encodedCursor == null || encodedCursor.isBlank()) {
            return null;
        }

        try {
            byte[] json = Base64.getUrlDecoder()
                    .decode(encodedCursor);
            return objectMapper.readValue(
                    json, SavedRecipeCursor.class);
        } catch (IllegalArgumentException | IOException e) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }
}
