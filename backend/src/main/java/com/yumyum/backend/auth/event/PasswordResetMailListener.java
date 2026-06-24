package com.yumyum.backend.auth.event;

import com.yumyum.backend.auth.service.PasswordResetMailer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

// 재설정 메일 발송을 트랜잭션 커밋 이후로 미룬다.
// - 커밋이 롤백되면 메일을 보내지 않는다(토큰 없는데 메일만 가는 상황 방지).
// - 발송 실패는 로깅만 하고 삼킨다 — forgot은 계정 열거 방지를 위해 항상 204여야 하므로
//   메일 실패가 응답(예외)으로 새어 나가면 안 된다(토큰은 이미 저장됐으니 재요청으로 복구 가능).
@Slf4j
@Component
@RequiredArgsConstructor
public class PasswordResetMailListener {

    private final PasswordResetMailer passwordResetMailer;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPasswordResetRequested(PasswordResetRequestedEvent event) {
        try {
            passwordResetMailer.sendResetLink(event.email(), event.rawToken());
        } catch (Exception e) {
            log.error("비밀번호 재설정 메일 발송 실패: {}", event.email(), e);
        }
    }
}
