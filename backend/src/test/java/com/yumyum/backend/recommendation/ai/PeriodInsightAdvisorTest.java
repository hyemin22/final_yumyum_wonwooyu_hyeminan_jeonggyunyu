package com.yumyum.backend.recommendation.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.statistics.domain.DailySummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class PeriodInsightAdvisorTest {

    private static final String BASE_URL = "https://gms.test/v1";
    private static final int MAX_TOKENS = 1024;

    private MockRestServiceServer server;
    private PeriodInsightAdvisor advisor;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(BASE_URL)
                .defaultHeader("Authorization", "Bearer test-key");
        server = MockRestServiceServer.bindTo(builder).build();
        advisor = new PeriodInsightAdvisor(builder.build(), new ObjectMapper(), "gpt-4o-mini", MAX_TOKENS);
    }

    // periodLabel을 system 메시지에 끼워 넣고, 응답에서 insight 한 문장을 추출한다.
    @Test
    @DisplayName("generate — periodLabel 전달하고 insight 추출")
    void generate_success() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.messages[0].content", org.hamcrest.Matchers.containsString("이번 달")))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "{\\"insight\\":\\"이번 달 좋아요\\"}"}}]}
                        """, MediaType.APPLICATION_JSON));

        String result = advisor.generate("이번 달 (2026-06-01 ~ 2026-06-24)", List.of(summary()));

        assertThat(result).isEqualTo("이번 달 좋아요");
    }

    // ```json 코드펜스로 감싸진 응답도 파싱한다.
    @Test
    @DisplayName("generate — 코드펜스 응답도 파싱")
    void generate_fencedJson() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "```json\\n{\\"insight\\":\\"d\\"}\\n```"}}]}
                        """, MediaType.APPLICATION_JSON));

        String result = advisor.generate("오늘 (2026-06-24)", List.of(summary()));

        assertThat(result).isEqualTo("d");
    }

    // 상한(150자)을 넘는 응답은 말줄임표로 잘라서 반환한다.
    @Test
    @DisplayName("generate — 상한 초과 응답은 잘라서 반환")
    void generate_truncatesLong() {
        String longText = "가".repeat(200);
        String inner = "{\"insight\":\"" + longText + "\"}";
        String escaped = inner.replace("\"", "\\\"");
        String body = "{\"choices\": [{\"message\": {\"role\": \"assistant\", \"content\": \"" + escaped + "\"}}]}";

        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

        String result = advisor.generate("오늘 (2026-06-24)", List.of(summary()));

        assertThat(result.length()).isLessThanOrEqualTo(150);
        assertThat(result).endsWith("…");
    }

    // GMS 호출 실패는 AI_RESPONSE_FAILED로 변환한다.
    @Test
    @DisplayName("generate — GMS 실패 시 AI_RESPONSE_FAILED")
    void generate_gmsError() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> advisor.generate("오늘 (2026-06-24)", List.of(summary())))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    // insight 필드가 없으면 AI_RESPONSE_FAILED로 변환한다.
    @Test
    @DisplayName("generate — insight 누락 시 AI_RESPONSE_FAILED")
    void generate_missingField() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "{}"}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> advisor.generate("오늘 (2026-06-24)", List.of(summary())))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    private DailySummary summary() {
        DailySummary day = new DailySummary();
        day.setDay(LocalDate.of(2026, 6, 19));
        day.setKcalTotal(1800);
        day.setCarbG(200f);
        day.setProteinG(60f);
        day.setFatG(50f);
        return day;
    }
}
