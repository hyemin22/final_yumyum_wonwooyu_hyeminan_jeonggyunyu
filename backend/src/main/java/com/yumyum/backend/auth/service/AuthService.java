package com.yumyum.backend.auth.service;

import com.yumyum.backend.auth.domain.AuthIdentity;
import com.yumyum.backend.auth.domain.RefreshToken;
import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.auth.dto.AuthTokenResponse;
import com.yumyum.backend.auth.dto.EmailLoginRequest;
import com.yumyum.backend.auth.dto.EmailSignupRequest;
import com.yumyum.backend.auth.dto.KakaoLoginRequest;
import com.yumyum.backend.auth.dto.TokenRefreshRequest;
import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.auth.kakao.KakaoClient;
import com.yumyum.backend.auth.kakao.KakaoUserInfo;
import com.yumyum.backend.auth.mapper.AuthIdentityMapper;
import com.yumyum.backend.auth.mapper.RefreshTokenMapper;
import com.yumyum.backend.auth.mapper.UserMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.dao.DataIntegrityViolationException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    private final UserMapper userMapper;
    private final AuthIdentityMapper authIdentityMapper;
    private final RefreshTokenMapper refreshTokenMapper;
    private final JwtProvider jwtProvider;
    private final PasswordEncoder passwordEncoder;
    private final KakaoClient kakaoClient;

    public AuthTokenResponse kakaoLogin(KakaoLoginRequest req) {
        KakaoUserInfo kakaoUser = kakaoClient.getUserInfo(req.getCode(), req.getRedirectUri());
        if (kakaoUser.getId() == null) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }
        String providerUid = String.valueOf(kakaoUser.getId());

        AuthIdentity identity = authIdentityMapper.findByProviderAndProviderUid("kakao", providerUid);

        if (identity == null) {
            try {
                User user = new User();
                user.setNickname(kakaoNickname(kakaoUser));
                user.setIsOnboarded(false);
                userMapper.insert(user);

                AuthIdentity newIdentity = new AuthIdentity();
                newIdentity.setUserId(user.getId());
                newIdentity.setProvider("kakao");
                newIdentity.setProviderUid(providerUid);
                newIdentity.setEmail(kakaoUser.getEmail());
                authIdentityMapper.insert(newIdentity);

                return issueTokens(user.getId(), false);
            } catch (DataIntegrityViolationException e) {
                // 동시 가입 경쟁 — 이미 생성된 계정으로 로그인
                identity = authIdentityMapper.findByProviderAndProviderUid("kakao", providerUid);
            }
        }

        User user = userMapper.findById(identity.getUserId());
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        return issueTokens(user.getId(), user.getIsOnboarded());
    }

    public AuthTokenResponse emailSignup(EmailSignupRequest req) {
        if (authIdentityMapper.findByProviderAndEmail("email", req.getEmail()) != null) {
            throw new BusinessException(ErrorCode.EMAIL_DUPLICATE);
        }

        User user = new User();
        user.setNickname(emailPrefix(req.getEmail()));
        user.setIsOnboarded(false);
        userMapper.insert(user);

        AuthIdentity identity = new AuthIdentity();
        identity.setUserId(user.getId());
        identity.setProvider("email");
        identity.setEmail(req.getEmail());
        identity.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        authIdentityMapper.insert(identity);

        return issueTokens(user.getId(), false);
    }

    public AuthTokenResponse emailLogin(EmailLoginRequest req) {
        AuthIdentity identity = authIdentityMapper.findByProviderAndEmail("email", req.getEmail());
        if (identity == null || !passwordEncoder.matches(req.getPassword(), identity.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }

        User user = userMapper.findById(identity.getUserId());
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        return issueTokens(user.getId(), user.getIsOnboarded());
    }

    public AuthTokenResponse tokenRefresh(TokenRefreshRequest req) {
        Claims claims;
        try {
            claims = jwtProvider.getClaims(req.getRefresh());
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        if (!"refresh".equals(claims.get("type", String.class))) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        RefreshToken stored = refreshTokenMapper.findByToken(req.getRefresh());
        if (stored == null) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        Long userId = Long.parseLong(claims.getSubject());
        if (!stored.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        if (refreshTokenMapper.consume(req.getRefresh()) == 0) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        User user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        return issueTokens(userId, user.getIsOnboarded());
    }

    public void logout(Long userId, String refreshToken) {
        refreshTokenMapper.deleteByTokenAndUserId(refreshToken, userId);
    }

    private AuthTokenResponse issueTokens(Long userId, boolean isOnboarded) {
        String access = jwtProvider.createAccessToken(userId);
        String refresh = jwtProvider.createRefreshToken(userId);

        LocalDateTime expiresAt = LocalDateTime.now()
                .plusSeconds(jwtProvider.getRefreshExpiryMs() / 1000);

        RefreshToken rt = new RefreshToken();
        rt.setUserId(userId);
        rt.setToken(refresh);
        rt.setExpiresAt(expiresAt);
        refreshTokenMapper.insert(rt);

        return new AuthTokenResponse(access, refresh, isOnboarded);
    }

    private String emailPrefix(String email) {
        int atIdx = email.indexOf('@');
        return email.substring(0, Math.min(atIdx, 50));
    }

    private String kakaoNickname(KakaoUserInfo kakaoUser) {
        String email = kakaoUser.getEmail();
        if (email != null && email.contains("@")) {
            return emailPrefix(email);
        }
        String uid = String.valueOf(kakaoUser.getId());
        return "kakao_" + uid.substring(Math.max(0, uid.length() - 6));
    }
}
