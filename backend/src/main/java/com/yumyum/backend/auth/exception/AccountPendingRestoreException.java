package com.yumyum.backend.auth.exception;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import lombok.Getter;

// 탈퇴 유예기간(30일) 내 계정으로 로그인 시도 시 던진다.
// 자동 복구하지 않고, 사용자가 복구 의사를 확인할 수 있도록 단기 복구 ticket을 함께 실어 보낸다.
// GlobalExceptionHandler가 이 ticket을 응답(restore_token)에 노출한다.
@Getter
public class AccountPendingRestoreException extends BusinessException {

    private final String restoreToken;

    public AccountPendingRestoreException(String restoreToken) {
        super(ErrorCode.ACCOUNT_PENDING_RESTORE);
        this.restoreToken = restoreToken;
    }
}
