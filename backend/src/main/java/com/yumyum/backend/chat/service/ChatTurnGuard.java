package com.yumyum.backend.chat.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

// 세션별 답변 생성 턴을 직렬화한다. 이미 처리 중인 세션에 새 요청이 오면 대기 없이 즉시 거부한다.
// 같은 세션에 질문을 동시에 보낼 때 질문·답변 저장 순서가 뒤섞이는 것을 막는다.
//
// 단일 인스턴스 전제의 인메모리 "처리 중" 상태. 멀티 인스턴스로 확장하려면 분산 락이나 DB 상태가 필요하다.
// add/remove가 원자적이라 락 맵의 제거 경쟁 문제가 없고, 처리가 끝나면 항상 비워져 무한 증가하지 않는다.
@Component
public class ChatTurnGuard {

    private final Set<Long> inProgressSessions = ConcurrentHashMap.newKeySet();

    public <T> T runExclusively(Long sessionId, Supplier<T> action) {
        if (!inProgressSessions.add(sessionId)) {
            throw new BusinessException(ErrorCode.CHAT_IN_PROGRESS);
        }
        try {
            return action.get();
        } finally {
            inProgressSessions.remove(sessionId);
        }
    }
}
