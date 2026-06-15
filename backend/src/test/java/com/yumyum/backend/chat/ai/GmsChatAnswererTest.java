package com.yumyum.backend.chat.ai;

import com.yumyum.backend.chat.domain.ChatMessage;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class GmsChatAnswererTest {

    private static final String BASE_URL = "https://gms.test/v1";
    private static final int MAX_TOKENS = 1024;

    private MockRestServiceServer server;
    private GmsChatAnswerer answerer;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(BASE_URL)
                .defaultHeader("Authorization", "Bearer test-key");
        server = MockRestServiceServer.bindTo(builder).build();
        answerer = new GmsChatAnswerer(builder.build(), "gpt-4o-mini", MAX_TOKENS);
    }

    // 레시피 컨텍스트로 GMS에 system+history 메시지를 전달하고 응답 content를 반환한다.
    @Test
    @DisplayName("answer — GMS 응답에서 답변 content를 추출한다")
    void answer_success() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(jsonPath("$.model").value("gpt-4o-mini"))
                .andExpect(jsonPath("$.max_tokens").value(MAX_TOKENS))
                .andExpect(jsonPath("$.messages[0].role").value("system"))
                .andExpect(jsonPath("$.messages[1].role").value("user"))
                .andExpect(jsonPath("$.messages[1].content").value("재료가 뭐야?"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "재료는 김치, 돼지고기입니다"}}]}
                        """, MediaType.APPLICATION_JSON));

        String result = answerer.answer(context());

        assertThat(result).isEqualTo("재료는 김치, 돼지고기입니다");
    }

    // GMS 호출이 실패하면 AI_RESPONSE_FAILED로 변환한다.
    @Test
    @DisplayName("answer — GMS 호출 실패 시 AI_RESPONSE_FAILED 예외를 던진다")
    void answer_gmsError_throwsAiResponseFailed() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> answerer.answer(context()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    // 응답 형식이 예상과 다르면 AI_RESPONSE_FAILED로 변환한다.
    @Test
    @DisplayName("answer — 응답 파싱 실패 시 AI_RESPONSE_FAILED 예외를 던진다")
    void answer_malformedResponse_throwsAiResponseFailed() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> answerer.answer(context()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    // content가 null이면 DB NOT NULL 제약(500) 전에 AI_RESPONSE_FAILED(502)로 변환한다.
    @Test
    @DisplayName("answer — content가 null이면 AI_RESPONSE_FAILED 예외를 던진다")
    void answer_nullContent_throwsAiResponseFailed() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": null}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> answerer.answer(context()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    // content가 공백뿐이면 유효한 답변이 아니므로 AI_RESPONSE_FAILED로 변환한다.
    @Test
    @DisplayName("answer — content가 공백이면 AI_RESPONSE_FAILED 예외를 던진다")
    void answer_blankContent_throwsAiResponseFailed() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "   "}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> answerer.answer(context()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    // content가 DB 저장 한도(TEXT 65,535 byte)를 넘으면 저장 전에 AI_RESPONSE_FAILED(502)로 변환한다.
    @Test
    @DisplayName("answer — content가 저장 한도를 초과하면 AI_RESPONSE_FAILED 예외를 던진다")
    void answer_oversizedContent_throwsAiResponseFailed() {
        String oversized = "a".repeat(65_536); // 65,536 byte > TEXT 한도(65,535)
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess(
                        "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"" + oversized + "\"}}]}",
                        MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> answerer.answer(context()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    private ChatContext context() {
        ChatMessage userMessage = new ChatMessage();
        userMessage.setRole("user");
        userMessage.setContent("재료가 뭐야?");

        return new ChatContext(
                "김치찌개",
                List.of("김치 200g", "돼지고기 100g"),
                List.of("재료를 볶는다", "물을 넣고 끓인다"),
                List.of(userMessage));
    }
}
