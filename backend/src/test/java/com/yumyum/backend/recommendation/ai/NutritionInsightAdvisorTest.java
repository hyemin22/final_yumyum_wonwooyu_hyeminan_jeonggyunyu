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

class NutritionInsightAdvisorTest {

    private static final String BASE_URL = "https://gms.test/v1";
    private static final int MAX_TOKENS = 1024;

    private MockRestServiceServer server;
    private NutritionInsightAdvisor advisor;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(BASE_URL)
                .defaultHeader("Authorization", "Bearer test-key");
        server = MockRestServiceServer.bindTo(builder).build();
        advisor = new NutritionInsightAdvisor(builder.build(), new ObjectMapper(), "gpt-4o-mini", MAX_TOKENS);
    }

    // 오늘·이번주·이번달 섹션을 user 메시지로 전달하고, 응답에서 3개 인사이트를 추출한다.
    @Test
    @DisplayName("generate — 3섹션 전달하고 daily/weekly/monthly 추출")
    void generate_success() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.messages[1].content", org.hamcrest.Matchers.containsString("이번 달")))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "{\\"daily\\":\\"오늘 좋아요\\",\\"weekly\\":\\"이번 주 보통\\",\\"monthly\\":\\"이번 달 우수\\"}"}}]}
                        """, MediaType.APPLICATION_JSON));

        NutritionInsightResult result = advisor.generate(context());

        assertThat(result.getDaily()).isEqualTo("오늘 좋아요");
        assertThat(result.getWeekly()).isEqualTo("이번 주 보통");
        assertThat(result.getMonthly()).isEqualTo("이번 달 우수");
    }

    // ```json 코드펜스로 감싸진 응답도 파싱한다.
    @Test
    @DisplayName("generate — 코드펜스 응답도 파싱")
    void generate_fencedJson() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "```json\\n{\\"daily\\":\\"d\\",\\"weekly\\":\\"w\\",\\"monthly\\":\\"m\\"}\\n```"}}]}
                        """, MediaType.APPLICATION_JSON));

        NutritionInsightResult result = advisor.generate(context());

        assertThat(result.getMonthly()).isEqualTo("m");
    }

    // 상한(150자)을 넘는 응답은 말줄임표로 잘라서 반환한다.
    @Test
    @DisplayName("generate — 상한 초과 응답은 잘라서 반환")
    void generate_truncatesLong() {
        String longText = "가".repeat(200);
        String inner = "{\"daily\":\"짧음\",\"weekly\":\"짧음\",\"monthly\":\"" + longText + "\"}";
        String escaped = inner.replace("\"", "\\\"");
        String body = "{\"choices\": [{\"message\": {\"role\": \"assistant\", \"content\": \"" + escaped + "\"}}]}";

        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

        NutritionInsightResult result = advisor.generate(context());

        assertThat(result.getMonthly().length()).isLessThanOrEqualTo(150);
        assertThat(result.getMonthly()).endsWith("…");
        assertThat(result.getDaily()).isEqualTo("짧음");
    }

    // GMS 호출 실패는 AI_RESPONSE_FAILED로 변환한다.
    @Test
    @DisplayName("generate — GMS 실패 시 AI_RESPONSE_FAILED")
    void generate_gmsError() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> advisor.generate(context()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    // 세 항목 중 하나라도 비면 AI_RESPONSE_FAILED로 변환한다.
    @Test
    @DisplayName("generate — monthly 누락 시 AI_RESPONSE_FAILED")
    void generate_missingField() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "{\\"daily\\":\\"d\\",\\"weekly\\":\\"w\\"}"}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> advisor.generate(context()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    private NutritionInsightContext context() {
        DailySummary day = new DailySummary();
        day.setDay(LocalDate.of(2026, 6, 19));
        day.setKcalTotal(1800);
        day.setCarbG(200f);
        day.setProteinG(60f);
        day.setFatG(50f);
        return new NutritionInsightContext(
                LocalDate.of(2026, 6, 19),
                LocalDate.of(2026, 6, 15),
                LocalDate.of(2026, 6, 1),
                List.of(day), List.of(day), List.of(day));
    }
}
