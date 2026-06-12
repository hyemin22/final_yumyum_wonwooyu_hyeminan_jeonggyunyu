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
public class Base64JsonCursorCodec {

    private final ObjectMapper objectMapper;

    // 객체를 JSON으로 직렬화하고 URL-safe Base64 문자열로 변환한다.
    public String encode(Object cursor, String errorMessage) {
        try {
            byte[] json = objectMapper.writeValueAsBytes(cursor);
            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(json);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(errorMessage, e);
        }
    }

    // URL-safe Base64 커서를 지정한 객체 타입으로 복원한다.
    public <T> T decode(String encodedCursor, Class<T> cursorType) {
        if (encodedCursor == null || encodedCursor.isBlank()) {
            return null;
        }

        try {
            byte[] json = Base64.getUrlDecoder()
                    .decode(encodedCursor);
            return objectMapper.readValue(json, cursorType);
        } catch (IllegalArgumentException | IOException e) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }
}
