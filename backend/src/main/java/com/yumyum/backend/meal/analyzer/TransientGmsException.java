package com.yumyum.backend.meal.analyzer;

// GMS 호출이 5xx·timeout·네트워크 오류처럼 재시도하면 성공할 수 있는 일시적 실패임을 나타낸다.
// 잘못된 응답 내용(파싱 실패·비음식 사진 등)은 재시도해도 결과가 같으므로 이 예외로 감싸지 않는다.
public class TransientGmsException extends RuntimeException {
    public TransientGmsException(Throwable cause) {
        super(cause);
    }
}
