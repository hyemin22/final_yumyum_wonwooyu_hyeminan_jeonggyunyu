package com.yumyum.backend.common.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 예외 → ProblemDetail 매핑만 검증하므로 Spring 컨텍스트가 필요 없다.
// standalone MockMvc로 가짜 컨트롤러 하나에 GlobalExceptionHandler(@RestControllerAdvice)만 엮는다.
// 과거엔 @WebMvcTest가 앱의 모든 컨트롤러를 스캔해, 컨트롤러가 새로 추가될 때마다 그 의존 서비스를
// 여기에 @MockitoBean으로 일일이 보강해야 했고 누락되면 컨텍스트 로드가 통째로 깨졌다(머지충돌 자석).
// standalone은 컨텍스트도 서비스 mock 목록도 없어, 새 컨트롤러가 생겨도 이 테스트가 깨지지 않는다.
class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new FakeController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @RestController
    static class FakeController {

        @GetMapping("/test/business-exception")
        void throwBusiness() {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }

        @GetMapping("/test/unknown-exception")
        void throwUnknown() {
            throw new RuntimeException("예상치 못한 오류");
        }
    }

    @Test
    @DisplayName("BusinessException — 해당 ErrorCode의 status·code·message 반환")
    void businessException_returnsErrorResponse() throws Exception {
        mockMvc.perform(get("/test/business-exception"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").value(ErrorCode.USER_NOT_FOUND.getMessage()));
    }

    @Test
    @DisplayName("처리되지 않은 예외 — 500 INTERNAL_ERROR 반환")
    void unhandledException_returns500() throws Exception {
        mockMvc.perform(get("/test/unknown-exception"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.detail").value(ErrorCode.INTERNAL_ERROR.getMessage()));
    }
}
