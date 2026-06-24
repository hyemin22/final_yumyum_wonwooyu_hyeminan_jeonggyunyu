package com.yumyum.backend.auth.mapper;

import com.yumyum.backend.auth.domain.PasswordResetToken;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PasswordResetTokenMapper {
    void insert(PasswordResetToken token);

    // 미사용·미만료 토큰만 조회한다(used_at IS NULL AND expires_at > NOW()).
    PasswordResetToken findUsableByHash(String tokenHash);

    // 1회용 보장 — affected rows == 0이면 이미 사용/만료된 토큰이다.
    int consume(String tokenHash);

    // 같은 유저의 기존 토큰을 모두 삭제한다(사용·미사용 무관 — forgot 재요청 시 직전 토큰을 정리해 활성 토큰을 하나로 유지).
    void deleteByUserId(Long userId);
}
