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

class GmsInsightAdvisorTest {

    private static final String BASE_URL = "https://gms.test/v1";
    private static final int MAX_TOKENS = 1024;

    private MockRestServiceServer server;
    private GmsInsightAdvisor advisor;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(BASE_URL)
                .defaultHeader("Authorization", "Bearer test-key");
        server = MockRestServiceServer.bindTo(builder).build();
        advisor = new GmsInsightAdvisor(builder.build(), new ObjectMapper(), "gpt-4o-mini", MAX_TOKENS);
    }

    // 7일 요약과 부족 키워드를 user 메시지로 전달하고, 응답에서 키워드·인사이트를 추출한다.
    @Test
    @DisplayName("generate — 7일 요약을 전달하고 키워드·인사이트를 추출한다")
    void generate_success() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.messages[1].content", org.hamcrest.Matchers.containsString("고단백")))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "{\\"keywords\\":[\\"고단백\\",\\"두부\\"],\\"insight\\":\\"단백질이 부족해요\\"}"}}]}
                        """, MediaType.APPLICATION_JSON));

        InsightResult result = advisor.generate(context("고단백"));

        assertThat(result.getKeywords()).containsExactly("고단백", "두부");
        assertThat(result.getInsight()).isEqualTo("단백질이 부족해요");
    }

    // 신규 유저처럼 지난 7일 기록이 없어 keywords가 빈 배열이어도, insight 문구만 있으면 성공으로 처리한다.
    @Test
    @DisplayName("generate — keywords가 빈 배열이어도 insight만 있으면 성공한다")
    void generate_emptyKeywords_stillSucceeds() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "{\\"keywords\\":[],\\"insight\\":\\"아직 기록이 부족해요\\"}"}}]}
                        """, MediaType.APPLICATION_JSON));

        InsightResult result = advisor.generate(context(null));

        assertThat(result.getKeywords()).isEmpty();
        assertThat(result.getInsight()).isEqualTo("아직 기록이 부족해요");
    }

    // ```json 코드펜스로 감싸진 응답도 펜스를 제거하고 정상 파싱한다.
    @Test
    @DisplayName("generate — 코드펜스로 감싸진 응답도 파싱한다")
    void generate_fencedJson_parsesSuccessfully() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "```json\\n{\\"keywords\\":[\\"탄수\\"],\\"insight\\":\\"탄수화물이 부족해요\\"}\\n```"}}]}
                        """, MediaType.APPLICATION_JSON));

        InsightResult result = advisor.generate(context("탄수"));

        assertThat(result.getKeywords()).containsExactly("탄수");
    }

    // GMS 호출이 실패하면 AI_RESPONSE_FAILED로 변환한다.
    @Test
    @DisplayName("generate — GMS 호출 실패 시 AI_RESPONSE_FAILED 예외를 던진다")
    void generate_gmsError_throwsAiResponseFailed() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> advisor.generate(context(null)))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    // insight가 비어 있으면(keywords 유무와 무관) AI_RESPONSE_FAILED로 변환한다.
    @Test
    @DisplayName("generate — insight가 없으면 AI_RESPONSE_FAILED 예외를 던진다")
    void generate_blankInsight_throwsAiResponseFailed() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "{\\"keywords\\":[\\"고단백\\"],\\"insight\\":\\"\\"}"}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> advisor.generate(context("고단백")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    // JSON으로 파싱할 수 없는 응답은 AI_RESPONSE_FAILED로 변환한다.
    @Test
    @DisplayName("generate — JSON 파싱 실패 시 AI_RESPONSE_FAILED 예외를 던진다")
    void generate_malformedJson_throwsAiResponseFailed() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "이건 JSON이 아님"}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> advisor.generate(context(null)))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    private InsightContext context(String deficitKeyword) {
        DailySummary day = new DailySummary();
        day.setDay(LocalDate.of(2026, 6, 19));
        day.setKcalTotal(1800);
        day.setCarbG(200f);
        day.setProteinG(60f);
        day.setFatG(50f);
        return new InsightContext(List.of(day), deficitKeyword);
    }
}
