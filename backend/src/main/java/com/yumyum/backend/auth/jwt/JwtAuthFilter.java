package com.yumyum.backend.auth.jwt;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yumyum.backend.common.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtProvider jwtProvider;
    private final ObjectMapper objectMapper;

    // OncePerRequestFilter가 요청당 1회 실행을 보장하며 이 메서드를 호출함
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String token = resolveToken(request);

        if (token != null) {
            try {
                Claims claims = jwtProvider.getClaims(token); // 서명 검증 + claims 추출

                // refresh 토큰으로 일반 API 접근하는 케이스 차단
                if (!"access".equals(claims.get("type", String.class))) {
                    sendErrorResponse(response, ErrorCode.INVALID_TOKEN, ErrorCode.INVALID_TOKEN.getMessage());
                    return;
                }

                Long userId = Long.parseLong(claims.getSubject());

                // principal=userId, credentials=null(JWT 검증 완료), authorities=ROLE_USER
                // authorities를 넘기면 Spring Security가 인증 완료 상태로 판단함
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                        userId, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
                SecurityContextHolder.getContext().setAuthentication(auth);

            } catch (ExpiredJwtException e) {
                sendErrorResponse(response, ErrorCode.INVALID_TOKEN, "만료된 토큰입니다");
                return;
            } catch (JwtException | IllegalArgumentException e) {
                sendErrorResponse(response, ErrorCode.INVALID_TOKEN, ErrorCode.INVALID_TOKEN.getMessage());
                return;
            }
        }

        // 토큰 없으면 인증 정보 없이 통과 — SecurityConfig의 permitAll/authenticated가 이후에 판단
        chain.doFilter(request, response);
    }

    // "Bearer {token}" 형식에서 토큰 부분만 추출
    private String resolveToken(HttpServletRequest request) {
        String bearer = request.getHeader("Authorization");
        if (bearer != null && bearer.startsWith("Bearer ")) {
            return bearer.substring(7);
        }
        return null;
    }

    // GlobalExceptionHandler가 Filter 레벨 예외를 잡지 못하므로 직접 JSON 응답 작성
    private void sendErrorResponse(HttpServletResponse response, ErrorCode errorCode, String message)
            throws IOException {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(errorCode.getStatus(), message);
        problem.setProperty("code", errorCode.name());
        response.setStatus(errorCode.getStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), problem);
    }
}
