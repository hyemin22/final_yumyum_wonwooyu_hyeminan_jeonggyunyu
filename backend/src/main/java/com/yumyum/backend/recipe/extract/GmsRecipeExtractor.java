package com.yumyum.backend.recipe.extract;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/**
 * GMS(SSAFY AI 게이트웨이)를 통해 자막에서 레시피를 추출한다.
 * GmsChatAnswerer와 동일한 gmsRestClient 빈을 재사용한다.
 *
 * GMS에 전달하는 프롬프트는 자막 → 레시피 JSON 형식을 지정하고,
 * 응답 JSON을 파싱해 RecipeExtraction으로 변환한다.
 */
@Primary
@Slf4j
@Component
public class GmsRecipeExtractor implements RecipeExtractor {

    private static final String SYSTEM_PROMPT = """
            너는 요리 영상 자막에서 레시피를 추출하는 AI야.
            아래 자막을 분석해서 다음 JSON 형식으로만 응답해. 다른 텍스트는 포함하지 마.

            자막이 실제 요리 과정(재료·조리 단계)을 설명하지 않는 영상(음악·토크·리뷰 등)이면
            "is_recipe"를 false로 하고 ingredients·steps는 빈 배열로 응답해.
            각 조리 단계(steps.text)는 200자 이내로 간결하게 작성해.

    		[매우 중요] title, tags, ingredients.name, steps.text 등 모든 텍스트 값은 자막이나 영상 제목에 외국어/한자가 있더라도 절대 그대로 쓰지 말고 무조건 100% 한국어로만 번역해서 작성해.

            [중요] 자막에 칼로리나 영양성분 정보가 직접 언급되지 않더라도, 추출된 재료와 분량을 바탕으로 반드시 일반적인 기준의 **합리적인 추정치를 직접 계산해서** 넣어. 영양성분을 절대 0으로 비워두지 마.
            자막의 `[N초]` 타임스탬프를 참고하여, 각 조리 단계(step)가 해당 영상에서 시작되는 시간(start_sec)과 종료되는 시간(end_sec)을 초 단위 정수로 추출해.

            {
              "is_recipe": 요리 레시피 영상이면 true, 아니면 false,
              "title": "레시피 이름(한국어)",
              "kcal": 총칼로리(정수, 정보가 없으면 재료 기반 추정치 계산),
              "carb_g": 탄수화물g(소수, 정보가 없으면 재료 기반 추정치 계산),
              "protein_g": 단백질g(소수, 정보가 없으면 재료 기반 추정치 계산),
              "fat_g": 지방g(소수, 정보가 없으면 재료 기반 추정치 계산),
              "cook_minutes": 조리시간분(정수, 정보가 없으면 조리 단계 기반 추정치),
              "difficulty": "easy|medium|hard 중 하나",
              "tags": ["태그1", "태그2"],
              "ingredients": [
                {"name": "재료명(한국어)", "amount": "양(숫자만)", "unit": "단위"}
              ],
              "steps": [
                {"text": "조리 단계 설명(한국어)", "start_sec": 시작초(정수, 모르면 0), "end_sec": 종료초(정수, 모르면 0)}
              ]
            }
            """;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String model;
    private final int maxTokens;

    public GmsRecipeExtractor(RestClient gmsRestClient,
                              ObjectMapper objectMapper,
                              @Value("${gms.model}") String model,
                              @Value("${gms.max-tokens}") int maxTokens) {
        this.restClient = gmsRestClient;
        this.objectMapper = objectMapper;
        this.model = model;
        this.maxTokens = maxTokens;
    }

    @Override
    public RecipeExtraction extract(String transcript, String title) {
        String userPrompt = "영상 제목: " + title + "\n\n자막:\n" + transcript;

        String jsonContent;
        try {
            Map<String, Object> response = restClient.post()
                    .uri("/chat/completions")
                    .body(Map.of(
                            "model", model,
                            "max_tokens", maxTokens,
                            "messages", List.of(
                                    Map.of("role", "system", "content", SYSTEM_PROMPT),
                                    Map.of("role", "user", "content", userPrompt))))
                    .retrieve()
                    .body(Map.class);

            jsonContent = extractContent(response);
        } catch (RestClientException e) {
            log.error("GMS 레시피 추출 호출 실패", e);
            throw new ExtractionFailedException("GMS 호출 실패", e);
        }

        return parseExtraction(jsonContent, title);
    }

    @SuppressWarnings("unchecked")
    private String extractContent(Map<String, Object> response) {
        if (response == null) {
            throw new ExtractionFailedException("GMS 응답이 null");
        }
        try {
            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
            Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
            Object content = message.get("content");
            if (!(content instanceof String text) || text.isBlank()) {
                throw new ExtractionFailedException("GMS content가 없음: " + response);
            }
            return text;
        } catch (ExtractionFailedException e) {
            throw e;
        } catch (RuntimeException e) {
            log.error("GMS 응답 파싱 실패: {}", response, e);
            throw new ExtractionFailedException("GMS 응답 구조 오류", e);
        }
    }

    private RecipeExtraction parseExtraction(String json, String fallbackTitle) {
        // GMS가 ```json ... ``` 블록으로 감싸는 경우를 제거한다
        String cleaned = json.trim();
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.replaceFirst("^```(?:json)?\\s*", "").replaceFirst("```\\s*$", "").trim();
        }

        try {
            Map<String, Object> map = objectMapper.readValue(
                    cleaned, new TypeReference<Map<String, Object>>() {});

            String title = getString(map, "title");
            if (title == null) {
                title = fallbackTitle;
            }

            List<ExtractedIngredient> ingredients = parseIngredients(map);
            List<ExtractedStep> steps = parseSteps(map);
            List<String> tags = parseTags(map);

            // is_recipe=false로 명시했거나, 재료·단계가 둘 다 비어있으면 요리 영상으로 보지 않는다.
            // 필드 누락 시(구버전 프롬프트 호환) 기본값은 true — 빈 ingredients+steps만으로 판단.
            boolean isRecipe = getBoolean(map, "is_recipe", true);
            if (!isRecipe || (ingredients.isEmpty() && steps.isEmpty())) {
                throw new ExtractionFailedException("레시피 영상으로 인식되지 않음");
            }

            return new RecipeExtraction(
                    title,
                    null,   // thumbnail: 워커가 TranscriptResult에서 덮어씀
                    null,   // durationSec: 워커가 덮어씀
                    getInteger(map, "kcal"),
                    getFloat(map, "carb_g"),
                    getFloat(map, "protein_g"),
                    getFloat(map, "fat_g"),
                    getInteger(map, "cook_minutes"),
                    normalizeDifficulty(getString(map, "difficulty")),
                    tags,
                    ingredients,
                    steps,
                    null // chapters: 파이썬 파싱 결과에서 워커가 덮어씀
            );
        } catch (ExtractionFailedException e) {
            throw e;
        } catch (Exception e) {
            log.error("레시피 JSON 파싱 실패: {}", cleaned, e);
            throw new ExtractionFailedException("JSON 파싱 오류", e);
        }
    }

    @SuppressWarnings("unchecked")
    private List<ExtractedIngredient> parseIngredients(Map<String, Object> map) {
        Object raw = map.get("ingredients");
        if (!(raw instanceof List<?> list)) return List.of();
        return list.stream()
                .filter(item -> item instanceof Map)
                .map(item -> {
                    Map<String, Object> ing = (Map<String, Object>) item;
                    return new ExtractedIngredient(
                            getString(ing, "name"),
                            getString(ing, "amount"),
                            getString(ing, "unit"));
                })
                .toList();
    }

    @SuppressWarnings("unchecked")
    private List<ExtractedStep> parseSteps(Map<String, Object> map) {
        Object raw = map.get("steps");
        if (!(raw instanceof List<?> list)) return List.of();
        return list.stream()
                .filter(item -> item instanceof Map)
                .map(item -> {
                    Map<String, Object> step = (Map<String, Object>) item;
                    Integer startSec = getInteger(step, "start_sec");
                    Integer endSec = getInteger(step, "end_sec");
                    return new ExtractedStep(getString(step, "text"), startSec != null ? startSec : 0, endSec != null ? endSec : 0);
                })
                .toList();
    }

    @SuppressWarnings("unchecked")
    private List<String> parseTags(Map<String, Object> map) {
        Object raw = map.get("tags");
        if (!(raw instanceof List<?> list)) return List.of();
        return list.stream()
                .filter(t -> t instanceof String)
                .map(t -> (String) t)
                .toList();
    }

    private String getString(Map<String, Object> map, String key) {
        Object v = map.get(key);
        return v instanceof String s ? s : null;
    }

    private Integer getInteger(Map<String, Object> map, String key) {
        Object v = map.get(key);
        if (v instanceof Integer i) return i;
        if (v instanceof Number n) return n.intValue();
        return null;
    }

    private Float getFloat(Map<String, Object> map, String key) {
        Object v = map.get(key);
        if (v instanceof Float f) return f;
        if (v instanceof Number n) return n.floatValue();
        return null;
    }

    private boolean getBoolean(Map<String, Object> map, String key, boolean defaultValue) {
        Object v = map.get(key);
        return v instanceof Boolean b ? b : defaultValue;
    }

    private String normalizeDifficulty(String raw) {
        if ("easy".equals(raw) || "medium".equals(raw) || "hard".equals(raw)) return raw;
        return "medium";  // 인식 불가 값은 중간으로 기본 처리
    }

    /** 레시피 추출 실패를 나타내는 예외. 워커가 catch해 markFailed를 호출한다. */
    public static class ExtractionFailedException extends RuntimeException {
        public ExtractionFailedException(String message) {
            super(message);
        }
        public ExtractionFailedException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
