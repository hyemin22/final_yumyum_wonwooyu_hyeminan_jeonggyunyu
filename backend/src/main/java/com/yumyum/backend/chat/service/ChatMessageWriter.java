package com.yumyum.backend.chat.service;

import com.yumyum.backend.chat.domain.ChatMessage;
import com.yumyum.backend.chat.mapper.ChatMessageMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// AI 응답 생성(외부 GMS 호출)이 성공한 뒤, 질문과 답변을 한 번의 짧은 트랜잭션으로 함께 저장한다.
// 느린 GMS 호출은 이 트랜잭션 밖에서 일어나 호출 동안 DB 커넥션을 점유하지 않으며,
// 답변 없이 질문만 커밋되는 고아 메시지도 생기지 않는다.
@Component
@RequiredArgsConstructor
public class ChatMessageWriter {

    private final ChatMessageMapper chatMessageMapper;

    @Transactional
    public ChatMessage saveTurn(Long sessionId, String question, String answer) {
        insert(sessionId, "user", question);
        return insert(sessionId, "assistant", answer);
    }

    private ChatMessage insert(Long sessionId, String role, String content) {
        ChatMessage message = new ChatMessage();
        message.setSessionId(sessionId);
        message.setRole(role);
        message.setContent(content);
        chatMessageMapper.insert(message);
        return message;
    }
}
