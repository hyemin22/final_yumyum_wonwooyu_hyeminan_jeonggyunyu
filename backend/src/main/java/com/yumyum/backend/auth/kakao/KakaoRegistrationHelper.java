package com.yumyum.backend.auth.kakao;

import com.yumyum.backend.auth.domain.AuthIdentity;
import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.auth.mapper.AuthIdentityMapper;
import com.yumyum.backend.auth.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class KakaoRegistrationHelper {

    private final UserMapper userMapper;
    private final AuthIdentityMapper authIdentityMapper;

    // REQUIRES_NEW: 이 트랜잭션이 실패해도 호출자 트랜잭션에 영향 없이 독립적으로 롤백
    // → users + auth_identity가 함께 롤백되어 orphan row 방지
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public User register(String nickname, String providerUid, String email) {
        User user = new User();
        user.setNickname(nickname);
        user.setIsOnboarded(false);
        userMapper.insert(user);

        AuthIdentity identity = new AuthIdentity();
        identity.setUserId(user.getId());
        identity.setProvider("kakao");
        identity.setProviderUid(providerUid);
        identity.setEmail(email);
        authIdentityMapper.insert(identity);

        return user;
    }
}
