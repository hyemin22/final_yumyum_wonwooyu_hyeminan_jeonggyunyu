package com.yumyum.backend.auth.jwt;

import com.yumyum.backend.common.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthFilterTest {

    @Mock
    private JwtProvider jwtProvider;

    @Mock
    private com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    @InjectMocks
    private JwtAuthFilter jwtAuthFilter;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

    @Mock
    private Claims claims;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("유효한 access 토큰 — SecurityContext에 인증 정보 설정 후 필터 체인 진행")
    void validAccessToken_setsAuthentication() throws Exception {
        given(request.getHeader("Authorization")).willReturn("Bearer valid.token.here");
        given(jwtProvider.getClaims("valid.token.here")).willReturn(claims);
        given(claims.get("type", String.class)).willReturn("access");
        given(claims.getSubject()).willReturn("1");

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal()).isEqualTo(1L);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("refresh 토큰으로 일반 API 접근 — 401 응답, 필터 체인 중단")
    void refreshToken_returns401() throws Exception {
        given(request.getHeader("Authorization")).willReturn("Bearer refresh.token");
        given(jwtProvider.getClaims("refresh.token")).willReturn(claims);
        given(claims.get("type", String.class)).willReturn("refresh");
        given(response.getWriter()).willReturn(new PrintWriter(new StringWriter()));

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(response).setStatus(ErrorCode.INVALID_TOKEN.getStatus().value());
        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    @DisplayName("Authorization 헤더 없음 — 인증 없이 필터 체인 진행")
    void noToken_continuesChainWithoutAuth() throws Exception {
        given(request.getHeader("Authorization")).willReturn(null);

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("만료된 토큰 — 401 응답, 필터 체인 중단")
    void expiredToken_returns401() throws Exception {
        given(request.getHeader("Authorization")).willReturn("Bearer expired.token");
        given(jwtProvider.getClaims("expired.token")).willThrow(ExpiredJwtException.class);
        given(response.getWriter()).willReturn(new PrintWriter(new StringWriter()));

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(response).setStatus(ErrorCode.INVALID_TOKEN.getStatus().value());
        verify(response).setContentType(MediaType.APPLICATION_JSON_VALUE);
        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    @DisplayName("위조된 토큰 — 401 응답, 필터 체인 중단")
    void invalidToken_returns401() throws Exception {
        given(request.getHeader("Authorization")).willReturn("Bearer bad.token");
        given(jwtProvider.getClaims("bad.token")).willThrow(JwtException.class);
        given(response.getWriter()).willReturn(new PrintWriter(new StringWriter()));

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(response).setStatus(ErrorCode.INVALID_TOKEN.getStatus().value());
        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    @DisplayName("Bearer 접두어 없는 헤더 — 인증 없이 필터 체인 진행")
    void nonBearerHeader_continuesChainWithoutAuth() throws Exception {
        given(request.getHeader("Authorization")).willReturn("Basic sometoken");

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
        verify(jwtProvider, never()).getClaims(anyString());
    }
}
