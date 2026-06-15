package com.yumyum.backend.chat.service;

import com.yumyum.backend.chat.domain.ChatSession;
import com.yumyum.backend.chat.mapper.ChatSessionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class ChatSessionFinder {

    private final ChatSessionMapper chatSessionMapper;

    // REQUIRES_NEW: 외부 트랜잭션 스냅샷(REPEATABLE READ) 우회 — 경쟁 요청이 커밋한 최신 row를 보기 위함
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ChatSession findByUserAndRecipe(Long userId, Long recipeId) {
        return chatSessionMapper.findByUserAndRecipe(userId, recipeId);
    }
}
