package com.yumyum.backend.chat.service;

import com.yumyum.backend.chat.domain.ChatMessage;
import com.yumyum.backend.chat.mapper.ChatMessageMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// 외부(GMS) 호출과 분리해, 메시지 한 건 저장을 짧은 독립 트랜잭션으로 처리한다.
// (질문 저장과 답변 저장이 각각 별도 트랜잭션으로 커밋되어, AI 호출 동안 DB 커넥션을 점유하지 않음)
@Component
@RequiredArgsConstructor
public class ChatMessageWriter {

    private final ChatMessageMapper chatMessageMapper;

    @Transactional
    public ChatMessage save(Long sessionId, String role, String content) {
        ChatMessage message = new ChatMessage();
        message.setSessionId(sessionId);
        message.setRole(role);
        message.setContent(content);
        chatMessageMapper.insert(message);
        return message;
    }
}
