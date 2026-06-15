package com.yumyum.backend.chat.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChatTurnGuardTest {

    private final ChatTurnGuard guard = new ChatTurnGuard();

    // 처리 중이 아니면 action을 실행하고 결과를 반환한다.
    @Test
    @DisplayName("runExclusively — 비어 있으면 action 실행 후 결과 반환")
    void runExclusively_runsAction() {
        String result = guard.runExclusively(5L, () -> "ok");

        assertThat(result).isEqualTo("ok");
    }

    // 처리가 끝나면 락이 풀려 같은 세션을 다시 실행할 수 있다.
    @Test
    @DisplayName("runExclusively — 처리 완료 후 같은 세션 재실행 가능")
    void runExclusively_releasesAfterCompletion() {
        guard.runExclusively(5L, () -> "first");

        String result = guard.runExclusively(5L, () -> "second");

        assertThat(result).isEqualTo("second");
    }

    // 예외로 끝나도 락이 풀려 같은 세션을 다시 실행할 수 있다.
    @Test
    @DisplayName("runExclusively — action 예외 후에도 락 해제")
    void runExclusively_releasesAfterException() {
        assertThatThrownBy(() -> guard.runExclusively(5L, () -> {
            throw new IllegalStateException("boom");
        })).isInstanceOf(IllegalStateException.class);

        String result = guard.runExclusively(5L, () -> "after");
        assertThat(result).isEqualTo("after");
    }

    // 같은 세션이 처리 중이면 새 요청은 대기 없이 CHAT_IN_PROGRESS로 거부한다.
    @Test
    @DisplayName("runExclusively — 같은 세션 처리 중이면 CHAT_IN_PROGRESS로 거부")
    void runExclusively_rejectsConcurrentSameSession() throws InterruptedException {
        CountDownLatch holding = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        Thread holder = new Thread(() -> guard.runExclusively(5L, () -> {
            holding.countDown();
            await(release);
            return null;
        }));
        holder.start();
        holding.await();

        try {
            assertThatThrownBy(() -> guard.runExclusively(5L, () -> "should not run"))
                    .isInstanceOf(BusinessException.class)
                    .extracting(e -> ((BusinessException) e).getErrorCode())
                    .isEqualTo(ErrorCode.CHAT_IN_PROGRESS);
        } finally {
            release.countDown();
            holder.join();
        }
    }

    // 다른 세션은 서로 막지 않는다.
    @Test
    @DisplayName("runExclusively — 다른 세션은 서로 차단하지 않음")
    void runExclusively_allowsDifferentSessions() throws InterruptedException {
        CountDownLatch holding = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        Thread holder = new Thread(() -> guard.runExclusively(1L, () -> {
            holding.countDown();
            await(release);
            return null;
        }));
        holder.start();
        holding.await();

        try {
            String result = guard.runExclusively(2L, () -> "other-session");
            assertThat(result).isEqualTo("other-session");
        } finally {
            release.countDown();
            holder.join();
        }
    }

    private void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
