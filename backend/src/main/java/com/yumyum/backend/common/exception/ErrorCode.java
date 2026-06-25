package com.yumyum.backend.common.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 400
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "잘못된 요청입니다"),
    INVALID_RESET_TOKEN(HttpStatus.BAD_REQUEST, "유효하지 않거나 만료된 재설정 링크입니다"),

    // 401
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "인증이 필요합니다"),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않은 토큰입니다"),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다"),

    // 403
    FORBIDDEN(HttpStatus.FORBIDDEN, "접근 권한이 없습니다"),

    // 404
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다"),
    MEAL_NOT_FOUND(HttpStatus.NOT_FOUND, "식사 기록을 찾을 수 없습니다"),
    MEAL_ITEM_NOT_FOUND(HttpStatus.NOT_FOUND, "음식 항목을 찾을 수 없습니다"),
    FOOD_NOT_FOUND(HttpStatus.NOT_FOUND, "음식을 찾을 수 없습니다"),
    RECIPE_NOT_FOUND(HttpStatus.NOT_FOUND, "레시피를 찾을 수 없습니다"),
    STORY_NOT_FOUND(HttpStatus.NOT_FOUND, "스토리를 찾을 수 없습니다"),
    CHAT_SESSION_NOT_FOUND(HttpStatus.NOT_FOUND, "채팅 세션을 찾을 수 없습니다"),

    // 409
    EMAIL_DUPLICATE(HttpStatus.CONFLICT, "이미 가입된 이메일입니다"),
    PASSWORD_LOGIN_NOT_SET(HttpStatus.CONFLICT, "비밀번호 로그인이 설정되지 않은 계정입니다"),
    RECIPE_URL_DUPLICATE(HttpStatus.CONFLICT, "이미 등록된 레시피 URL입니다"),
    RECIPE_NOT_PUBLISHABLE(HttpStatus.CONFLICT, "검토(review) 상태의 레시피만 게시할 수 있습니다"),
    CHAT_IN_PROGRESS(HttpStatus.CONFLICT, "이미 답변을 생성 중입니다"),
    ACCOUNT_PENDING_RESTORE(HttpStatus.CONFLICT, "탈퇴 유예기간 중인 계정입니다. 복구하시겠습니까?"),

    // 422
    MEAL_DATE_NOT_ALLOWED(HttpStatus.UNPROCESSABLE_ENTITY, "오늘 날짜의 식사만 등록·수정·삭제할 수 있습니다"),
    // 비밀번호 변경 — 401을 쓰지 않는다: 전역 인터셉터가 보호 경로 401을 세션 만료로 보고 refresh→로그아웃을 태운다(단순 오타가 강제 로그아웃이 됨).
    INVALID_PASSWORD(HttpStatus.UNPROCESSABLE_ENTITY, "현재 비밀번호가 올바르지 않습니다"),
    INVALID_NEW_PASSWORD(HttpStatus.UNPROCESSABLE_ENTITY, "비밀번호는 8자 이상이어야 합니다"),

    // 500
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 오류가 발생했습니다"),

    // 502
    AI_RESPONSE_FAILED(HttpStatus.BAD_GATEWAY, "AI 응답 생성에 실패했습니다");

    private final HttpStatus status;
    private final String message;
}
