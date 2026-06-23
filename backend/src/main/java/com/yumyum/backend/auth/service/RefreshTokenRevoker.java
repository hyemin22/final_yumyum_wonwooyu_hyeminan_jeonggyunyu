package com.yumyum.backend.auth.service;

import com.yumyum.backend.auth.mapper.RefreshTokenMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// reuse 탐지 폐기를 호출자(tokenRefresh)와 분리된 트랜잭션에서 수행하기 위한 빈.
// AuthService 안에서 self-invocation으로 호출하면 프록시를 거치지 않아 REQUIRES_NEW가 적용되지 않으므로
// 반드시 별도 빈으로 둔다(KakaoRegistrationHelper와 동일한 이유).
@Component
@RequiredArgsConstructor
public class RefreshTokenRevoker {

    private final RefreshTokenMapper refreshTokenMapper;

    // REQUIRES_NEW: 호출자가 직후 INVALID_TOKEN(RuntimeException)을 던져 바깥 트랜잭션이 롤백돼도,
    // family 폐기는 독립 트랜잭션에서 먼저 커밋돼 살아남는다 — reuse 탐지가 실제 DB에 반영되도록 한다.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeFamily(String familyId, Long userId) {
        refreshTokenMapper.deleteByFamilyId(familyId, userId);
    }
}
