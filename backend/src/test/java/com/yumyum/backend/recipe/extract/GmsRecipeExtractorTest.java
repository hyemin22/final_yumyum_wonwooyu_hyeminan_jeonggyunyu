package com.yumyum.backend.recipe.extract;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class GmsRecipeExtractorTest {

    private static final String BASE_URL = "https://gms.test/v1";
    private static final int MAX_TOKENS = 2048;

    private MockRestServiceServer server;
    private GmsRecipeExtractor extractor;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(BASE_URL)
                .defaultHeader("Authorization", "Bearer test-key");
        server = MockRestServiceServer.bindTo(builder).build();
        extractor = new GmsRecipeExtractor(builder.build(), new ObjectMapper(), "gpt-4o-mini", MAX_TOKENS);
    }

    // GMS가 레시피 JSON을 정상 반환하면 RecipeExtraction으로 파싱한다
    @Test
    @DisplayName("GMS 응답 정상 파싱 → RecipeExtraction 반환")
    void extract_success() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {
                          "choices": [{
                            "message": {
                              "role": "assistant",
                              "content": "{\\"title\\":\\"된장찌개\\",\\"kcal\\":350,\\"carb_g\\":30.5,\\"protein_g\\":20.0,\\"fat_g\\":12.0,\\"cook_minutes\\":25,\\"difficulty\\":\\"easy\\",\\"tags\\":[\\"한식\\",\\"국물\\"],\\"ingredients\\":[{\\"name\\":\\"된장\\",\\"amount\\":\\"2\\",\\"unit\\":\\"T\\"},{\\"name\\":\\"두부\\",\\"amount\\":\\"100\\",\\"unit\\":\\"g\\"}],\\"steps\\":[{\\"text\\":\\"물을 끓인다.\\"},{\\"text\\":\\"된장을 푼다.\\"}]}"
                            }
                          }]
                        }
                        """, MediaType.APPLICATION_JSON));

        RecipeExtraction result = extractor.extract("자막 텍스트", "된장찌개 영상");

        assertThat(result.title()).isEqualTo("된장찌개");
        assertThat(result.kcal()).isEqualTo(350);
        assertThat(result.difficulty()).isEqualTo("easy");
        assertThat(result.tags()).containsExactly("한식", "국물");
        assertThat(result.ingredients()).hasSize(2);
        assertThat(result.ingredients().get(0).name()).isEqualTo("된장");
        assertThat(result.steps()).hasSize(2);
        assertThat(result.steps().get(0).text()).isEqualTo("물을 끓인다.");
    }

    // GMS가 ```json ... ``` 블록으로 감싸도 정상 파싱한다
    @Test
    @DisplayName("```json 블록 감싸인 응답도 파싱 성공")
    void extract_withCodeBlock() {
        // content 값: ```json\n{"title":"볶음밥",...}\n```
        // JSON 내 이스케이프: \" → \\"  (JSON 문자열 안 큰따옴표)
        String responseBody = """
                {
                  "choices": [{
                    "message": {
                      "role": "assistant",
                      "content": "```json\\n{\\"title\\":\\"볶음밥\\",\\"difficulty\\":\\"easy\\",\\"tags\\":[],\\"ingredients\\":[{\\"name\\":\\"밥\\",\\"amount\\":\\"1\\",\\"unit\\":\\"공기\\"}],\\"steps\\":[{\\"text\\":\\"밥을 볶는다.\\"}]}\\n```"
                    }
                  }]
                }
                """;
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        RecipeExtraction result = extractor.extract("자막", "볶음밥");

        assertThat(result.title()).isEqualTo("볶음밥");
    }

    // difficulty 값이 인식 불가하면 "medium"으로 기본 처리한다
    @Test
    @DisplayName("인식 불가한 difficulty → medium으로 기본 처리")
    void extract_unknownDifficulty_defaultsMedium() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {"choices":[{"message":{"role":"assistant","content":"{\\"title\\":\\"레시피\\",\\"difficulty\\":\\"beginner\\",\\"tags\\":[],\\"ingredients\\":[{\\"name\\":\\"재료\\",\\"amount\\":\\"1\\",\\"unit\\":\\"개\\"}],\\"steps\\":[]}"}}]}
                        """, MediaType.APPLICATION_JSON));

        RecipeExtraction result = extractor.extract("자막", "제목");

        assertThat(result.difficulty()).isEqualTo("medium");
    }

    // GMS가 깨진 JSON을 반환하면 ExtractionFailedException이 발생한다
    @Test
    @DisplayName("깨진 JSON 응답 → ExtractionFailedException")
    void extract_brokenJson_throwsException() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {"choices":[{"message":{"role":"assistant","content":"이건 JSON이 아닙니다."}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> extractor.extract("자막", "제목"))
                .isInstanceOf(GmsRecipeExtractor.ExtractionFailedException.class);
    }

    // GMS 호출이 실패하면 ExtractionFailedException이 발생한다
    @Test
    @DisplayName("GMS 서버 오류 → ExtractionFailedException")
    void extract_serverError_throwsException() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServerError());

        assertThatThrownBy(() -> extractor.extract("자막", "제목"))
                .isInstanceOf(GmsRecipeExtractor.ExtractionFailedException.class);
    }

    // GMS가 is_recipe:false로 응답하면(요리 영상이 아님) ExtractionFailedException이 발생한다
    @Test
    @DisplayName("is_recipe:false → ExtractionFailedException")
    void extract_notRecipe_throwsException() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {"choices":[{"message":{"role":"assistant","content":"{\\"is_recipe\\":false,\\"title\\":\\"노래\\",\\"tags\\":[],\\"ingredients\\":[],\\"steps\\":[]}"}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> extractor.extract("자막", "제목"))
                .isInstanceOf(GmsRecipeExtractor.ExtractionFailedException.class);
    }

    // is_recipe 필드가 없는(구버전 프롬프트 호환) 응답이라도 ingredients·steps가 둘 다 비어있으면 실패로 처리한다
    @Test
    @DisplayName("is_recipe 필드 없음 + ingredients·steps 둘 다 빈 배열 → ExtractionFailedException")
    void extract_missingIsRecipeFieldAndEmptyContent_throwsException() {
        server.expect(requestTo(BASE_URL + "/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {"choices":[{"message":{"role":"assistant","content":"{\\"title\\":\\"제목만 있음\\",\\"tags\\":[],\\"ingredients\\":[],\\"steps\\":[]}"}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> extractor.extract("자막", "제목"))
                .isInstanceOf(GmsRecipeExtractor.ExtractionFailedException.class);
    }
}
