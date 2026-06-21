package com.yumyum.backend.meal.analyzer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.storage.PhotoStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

@ExtendWith(MockitoExtension.class)
class GmsMealAnalyzerTest {

    private static final String BASE_URL = "https://gms.test/v1";
    private static final int MAX_TOKENS = 1024;
    private static final long MEAL_ENTRY_ID = 1L;
    private static final String PHOTO_URL = "https://s3.example.com/meals/1/abc.jpg?sig=...";

    @Mock PhotoStorage photoStorage;

    private MockRestServiceServer server;
    private GmsMealAnalyzer analyzer;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(BASE_URL)
                .defaultHeader("Authorization", "Bearer test-key");
        server = MockRestServiceServer.bindTo(builder).build();
        analyzer = new GmsMealAnalyzer(builder.build(), new ObjectMapper(), photoStorage, "gpt-4o-mini", MAX_TOKENS);
    }

    // 음식 사진을 멀티모달(text+image_url) 메시지로 전달하고, 응답 항목을 합산해 결과를 만든다.
    @Test
    @DisplayName("analyze — 음식 사진 분석 결과를 항목 합산으로 반환한다")
    void analyze_success() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(jsonPath("$.model").value("gpt-4o-mini"))
                .andExpect(jsonPath("$.messages[0].role").value("system"))
                .andExpect(jsonPath("$.messages[1].role").value("user"))
                .andExpect(jsonPath("$.messages[1].content[0].type").value("text"))
                .andExpect(jsonPath("$.messages[1].content[1].type").value("image_url"))
                .andExpect(jsonPath("$.messages[1].content[1].image_url.url").value(PHOTO_URL))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "{\\"is_food\\":true,\\"items\\":[{\\"name\\":\\"백미밥\\",\\"grams\\":210,\\"kcal\\":310,\\"carb_g\\":68.6,\\"protein_g\\":5.6,\\"fat_g\\":0.6},{\\"name\\":\\"된장찌개\\",\\"grams\\":250,\\"kcal\\":110,\\"carb_g\\":8.5,\\"protein_g\\":7.2,\\"fat_g\\":4.8}]}"}}]}
                        """, MediaType.APPLICATION_JSON));

        MealAnalysisResult result = analyzer.analyze(MEAL_ENTRY_ID, PHOTO_URL);

        assertThat(result.getKcal()).isEqualTo(420);
        assertThat(result.getCarbG()).isEqualTo(77.1f);
        assertThat(result.getItems()).hasSize(2);
        assertThat(result.getItems().get(0).getName()).isEqualTo("백미밥");
        verify(photoStorage).storeText(
                "meals/ai-raw/" + MEAL_ENTRY_ID + ".json",
                """
                {"is_food":true,"items":[{"name":"백미밥","grams":210,"kcal":310,"carb_g":68.6,"protein_g":5.6,"fat_g":0.6},{"name":"된장찌개","grams":250,"kcal":110,"carb_g":8.5,"protein_g":7.2,"fat_g":4.8}]}""",
                "application/json");
    }

    // ```json 코드펜스로 감싸진 응답도 펜스를 제거하고 정상 파싱한다.
    @Test
    @DisplayName("analyze — 코드펜스로 감싸진 응답도 파싱한다")
    void analyze_fencedJson_parsesSuccessfully() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "```json\\n{\\"is_food\\":true,\\"items\\":[{\\"name\\":\\"김밥\\",\\"grams\\":200,\\"kcal\\":300,\\"carb_g\\":50,\\"protein_g\\":8,\\"fat_g\\":6}]}\\n```"}}]}
                        """, MediaType.APPLICATION_JSON));

        MealAnalysisResult result = analyzer.analyze(MEAL_ENTRY_ID, PHOTO_URL);

        assertThat(result.getKcal()).isEqualTo(300);
        assertThat(result.getItems()).hasSize(1);
    }

    // GMS 호출(5xx 등)이 실패하면 재시도 가능한 일시적 실패로 구분해 TransientGmsException을 던진다.
    @Test
    @DisplayName("analyze — GMS 호출 실패 시 TransientGmsException을 던진다")
    void analyze_gmsError_throwsTransientGmsException() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> analyzer.analyze(MEAL_ENTRY_ID, PHOTO_URL))
                .isInstanceOf(TransientGmsException.class);
        verify(photoStorage, never()).storeText(any(), any(), any());
    }

    // finish_reason=length(max_tokens로 잘림)는 JSON이 중간에 끊겨 파싱 실패로 이어지기 전에 명확히 실패 처리한다.
    @Test
    @DisplayName("analyze — finish_reason=length면 AI_RESPONSE_FAILED 예외를 던진다")
    void analyze_truncated_throwsAiResponseFailed() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"finish_reason": "length", "message": {"role": "assistant", "content": "{\\"is_food\\":true,\\"items\\":[{\\"name\\":\\"백미"}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> analyzer.analyze(MEAL_ENTRY_ID, PHOTO_URL))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
        verify(photoStorage, never()).storeText(any(), any(), any());
    }

    // content가 비어 있으면 AI_RESPONSE_FAILED로 변환한다.
    @Test
    @DisplayName("analyze — content가 비어 있으면 AI_RESPONSE_FAILED 예외를 던진다")
    void analyze_blankContent_throwsAiResponseFailed() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "   "}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> analyzer.analyze(MEAL_ENTRY_ID, PHOTO_URL))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    // JSON으로 파싱할 수 없는 응답은 AI_RESPONSE_FAILED로 변환한다.
    @Test
    @DisplayName("analyze — JSON 파싱 실패 시 AI_RESPONSE_FAILED 예외를 던진다")
    void analyze_malformedJson_throwsAiResponseFailed() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "이건 JSON이 아님"}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> analyzer.analyze(MEAL_ENTRY_ID, PHOTO_URL))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    // 음식 사진이 아니라고 판단되면(is_food:false) AI_RESPONSE_FAILED로 변환한다(분석 실패 = meal_entry.status=failed).
    @Test
    @DisplayName("analyze — is_food:false면 AI_RESPONSE_FAILED 예외를 던진다")
    void analyze_notFood_throwsAiResponseFailed() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "{\\"is_food\\":false,\\"items\\":[]}"}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> analyzer.analyze(MEAL_ENTRY_ID, PHOTO_URL))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    // is_food:true인데 items가 빈 배열이면(모델이 음식은 인식했지만 항목을 못 뽑은 경우) AI_RESPONSE_FAILED로 변환한다.
    @Test
    @DisplayName("analyze — items가 빈 배열이면 AI_RESPONSE_FAILED 예외를 던진다")
    void analyze_emptyItems_throwsAiResponseFailed() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "{\\"is_food\\":true,\\"items\\":[]}"}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> analyzer.analyze(MEAL_ENTRY_ID, PHOTO_URL))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    // kcal이 숫자가 아니라 숫자처럼 보이는 문자열("310")이면 0으로 대체하지 않고 실패 처리한다.
    @Test
    @DisplayName("analyze — kcal이 문자열이면 AI_RESPONSE_FAILED 예외를 던진다")
    void analyze_kcalAsString_throwsAiResponseFailed() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "{\\"is_food\\":true,\\"items\\":[{\\"name\\":\\"김밥\\",\\"grams\\":200,\\"kcal\\":\\"310\\",\\"carb_g\\":50,\\"protein_g\\":8,\\"fat_g\\":6}]}"}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> analyzer.analyze(MEAL_ENTRY_ID, PHOTO_URL))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    // kcal이 누락되면(결측) 0으로 대체하지 않고 실패 처리한다.
    @Test
    @DisplayName("analyze — kcal이 누락되면 AI_RESPONSE_FAILED 예외를 던진다")
    void analyze_missingKcal_throwsAiResponseFailed() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "{\\"is_food\\":true,\\"items\\":[{\\"name\\":\\"김밥\\",\\"grams\\":200,\\"carb_g\\":50,\\"protein_g\\":8,\\"fat_g\\":6}]}"}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> analyzer.analyze(MEAL_ENTRY_ID, PHOTO_URL))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    // kcal이 int 범위를 넘으면(intValue() wrap으로 음수가 될 수 있음) 실패 처리한다.
    @Test
    @DisplayName("analyze — kcal이 int 범위를 넘으면 AI_RESPONSE_FAILED 예외를 던진다")
    void analyze_kcalOverflow_throwsAiResponseFailed() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "{\\"is_food\\":true,\\"items\\":[{\\"name\\":\\"김밥\\",\\"grams\\":200,\\"kcal\\":3000000000,\\"carb_g\\":50,\\"protein_g\\":8,\\"fat_g\\":6}]}"}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> analyzer.analyze(MEAL_ENTRY_ID, PHOTO_URL))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    // name이 빈 문자열이면 실패 처리한다.
    @Test
    @DisplayName("analyze — name이 빈 문자열이면 AI_RESPONSE_FAILED 예외를 던진다")
    void analyze_blankName_throwsAiResponseFailed() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "{\\"is_food\\":true,\\"items\\":[{\\"name\\":\\"  \\",\\"grams\\":200,\\"kcal\\":300,\\"carb_g\\":50,\\"protein_g\\":8,\\"fat_g\\":6}]}"}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> analyzer.analyze(MEAL_ENTRY_ID, PHOTO_URL))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    // grams가 0 이하이면(모델이 음수·0을 줄 수 있음) 실패 처리한다.
    @Test
    @DisplayName("analyze — grams가 0 이하이면 AI_RESPONSE_FAILED 예외를 던진다")
    void analyze_nonPositiveGrams_throwsAiResponseFailed() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "{\\"is_food\\":true,\\"items\\":[{\\"name\\":\\"김밥\\",\\"grams\\":0,\\"kcal\\":300,\\"carb_g\\":50,\\"protein_g\\":8,\\"fat_g\\":6}]}"}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> analyzer.analyze(MEAL_ENTRY_ID, PHOTO_URL))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);
    }

    // raw 응답 S3 저장이 실패해도(예: 버킷 오류) 분석 자체는 계속 진행되어 정상 결과를 반환한다.
    @Test
    @DisplayName("analyze — raw 저장 실패해도 분석 결과는 정상 반환한다")
    void analyze_rawStorageFails_stillReturnsResult() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant", "content": "{\\"is_food\\":true,\\"items\\":[{\\"name\\":\\"김밥\\",\\"grams\\":200,\\"kcal\\":300,\\"carb_g\\":50,\\"protein_g\\":8,\\"fat_g\\":6}]}"}}]}
                        """, MediaType.APPLICATION_JSON));
        doThrow(new RuntimeException("S3 오류"))
                .when(photoStorage).storeText(any(), any(), any());

        MealAnalysisResult result = analyzer.analyze(MEAL_ENTRY_ID, PHOTO_URL);

        assertThat(result.getKcal()).isEqualTo(300);
    }
}
