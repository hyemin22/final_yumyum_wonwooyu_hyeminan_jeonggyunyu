package com.yumyum.backend.chat.support;

import com.yumyum.backend.recipe.support.Base64JsonCursorCodec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatMessageCursorCodec {

    private final Base64JsonCursorCodec base64JsonCursorCodec;

    // 마지막 메시지 ID를 URL-safe Base64 커서로 변환한다.
    public String encode(ChatMessageCursor cursor) {
        return base64JsonCursorCodec.encode(
                cursor,
                "대화 내역 커서를 생성할 수 없습니다");
    }

    // 클라이언트가 전달한 대화 내역 커서를 조회 조건으로 복원한다.
    public ChatMessageCursor decode(String encodedCursor) {
        return base64JsonCursorCodec.decode(
                encodedCursor,
                ChatMessageCursor.class);
    }
}
