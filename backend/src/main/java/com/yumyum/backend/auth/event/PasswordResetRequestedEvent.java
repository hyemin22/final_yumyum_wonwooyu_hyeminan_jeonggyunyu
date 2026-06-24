package com.yumyum.backend.auth.event;

// 비밀번호 재설정 요청 이벤트 — forgotPassword가 토큰을 저장한 뒤 발행한다.
// 메일 발송은 트랜잭션 커밋 이후(AFTER_COMMIT)에 처리해, 커밋이 롤백되면
// "메일은 갔는데 DB엔 토큰이 없는" 상태가 생기지 않도록 한다.
public record PasswordResetRequestedEvent(String email, String rawToken) {
}
