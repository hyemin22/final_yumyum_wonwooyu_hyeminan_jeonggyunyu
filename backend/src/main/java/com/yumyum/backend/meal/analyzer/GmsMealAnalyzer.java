package com.yumyum.backend.meal.analyzer;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.storage.PhotoStorage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// GMS(SSAFY AI 게이트웨이)를 통해 비전 모델로 끼니 사진을 분석한다.
// GmsChatAnswerer와 동일한 RestClient 호출·에러 변환 패턴을 따르되, user 메시지의
// content를 멀티모달 배열(텍스트+image_url)로 구성하는 점만 다르다.
@Primary
@Slf4j
@Component
public class GmsMealAnalyzer implements MealAnalyzer {

    private static final String SYSTEM_PROMPT = """
            너는 음식 사진을 분석해서 끼니의 영양 정보를 추정하는 AI야.
            사진을 보고 다음 JSON 형식으로만 응답해. 다른 텍스트는 포함하지 마.

            사진이 실제 음식이 아니면(사람·풍경·텍스트·빈 그릇 등) "is_food"를 false로 하고
            items는 빈 배열로 응답해.

            {
              "is_food": 음식 사진이면 true, 아니면 false,
              "items": [
                {
                  "name": "음식명",
                  "grams": 추정 섭취량(g, 숫자),
                  "kcal": 칼로리(정수),
                  "carb_g": 탄수화물(g, 소수),
                  "protein_g": 단백질(g, 소수),
                  "fat_g": 지방(g, 소수)
                }
              ]
            }
            """;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final PhotoStorage photoStorage;
    private final String model;
    private final int maxTokens;

    public GmsMealAnalyzer(RestClient gmsRestClient,
                            ObjectMapper objectMapper,
                            PhotoStorage photoStorage,
                            @Value("${gms.model}") String model,
                            @Value("${gms.max-tokens}") int maxTokens) {
        this.restClient = gmsRestClient;
        this.objectMapper = objectMapper;
        this.photoStorage = photoStorage;
        this.model = model;
        this.maxTokens = maxTokens;
    }

    @Override
    public MealAnalysisResult analyze(Long mealEntryId, String photoUrl) {
        String content;
        try {
            Map<String, Object> response = restClient.post()
                    .uri("/chat/completions")
                    .body(Map.of(
                            "model", model,
                            "max_tokens", maxTokens,
                            "messages", buildMessages(photoUrl)))
                    .retrieve()
                    .body(Map.class);

            content = extractContent(response);
        } catch (RestClientException e) {
            log.error("GMS 호출 실패", e);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }

        storeRawResponse(mealEntryId, content);

        return parseResult(content);
    }

    private List<Map<String, Object>> buildMessages(String photoUrl) {
        return List.of(
                Map.of("role", "system", "content", SYSTEM_PROMPT),
                Map.of("role", "user", "content", List.of(
                        Map.of("type", "text", "text", "이 사진 속 음식을 분석해줘."),
                        Map.of("type", "image_url", "image_url", Map.of("url", photoUrl)))));
    }

    // AI 분석 원본 응답은 S3에 보관하고 DB에는 저장하지 않는다(설계 규칙).
    // 보관 실패가 분석 자체를 막아서는 안 되므로 best-effort로 처리한다.
    private void storeRawResponse(Long mealEntryId, String content) {
        try {
            photoStorage.storeText("meals/ai-raw/" + mealEntryId + ".json", content, "application/json");
        } catch (Exception e) {
            log.warn("AI 분석 원본 응답 S3 저장 실패: mealEntryId={}", mealEntryId, e);
        }
    }

    @SuppressWarnings("unchecked")
    private String extractContent(Map<String, Object> response) {
        if (response == null) {
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
        Object content;
        try {
            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
            Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
            content = message.get("content");
        } catch (RuntimeException e) {
            log.error("GMS 응답 파싱 실패: {}", response, e);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
        if (!(content instanceof String text) || text.isBlank()) {
            log.error("GMS 응답에 유효한 content가 없습니다: {}", response);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
        return text;
    }

    // 응답이 ```json 코드블록으로 감싸져 오는 경우를 대비해 펜스를 제거하고 JSON으로 파싱한다.
    @SuppressWarnings("unchecked")
    private MealAnalysisResult parseResult(String content) {
        String cleaned = content.strip()
                .replaceFirst("^```(?:json)?\\s*", "")
                .replaceFirst("```\\s*$", "");

        Map<String, Object> parsed;
        try {
            parsed = objectMapper.readValue(cleaned, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            log.error("GMS 분석 응답이 JSON 형식이 아닙니다: {}", content, e);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }

        Object isFood = parsed.get("is_food");
        if (!Boolean.TRUE.equals(isFood)) {
            log.warn("음식 사진으로 인식되지 않았습니다: {}", parsed);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }

        List<Map<String, Object>> rawItems = (List<Map<String, Object>>) parsed.getOrDefault("items", List.of());
        if (rawItems.isEmpty()) {
            log.error("GMS 분석 응답에 items가 없습니다: {}", parsed);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }

        List<EstimatedFoodItem> items = new ArrayList<>();
        for (Map<String, Object> raw : rawItems) {
            items.add(new EstimatedFoodItem(
                    (String) raw.get("name"),
                    toFloat(raw.get("grams")),
                    toInt(raw.get("kcal")),
                    toFloat(raw.get("carb_g")),
                    toFloat(raw.get("protein_g")),
                    toFloat(raw.get("fat_g"))));
        }

        int kcal = items.stream().mapToInt(EstimatedFoodItem::getKcal).sum();
        float carbG = sumFloat(items, EstimatedFoodItem::getCarbG);
        float proteinG = sumFloat(items, EstimatedFoodItem::getProteinG);
        float fatG = sumFloat(items, EstimatedFoodItem::getFatG);

        return new MealAnalysisResult(kcal, carbG, proteinG, fatG, items);
    }

    private float sumFloat(List<EstimatedFoodItem> items, java.util.function.ToDoubleFunction<EstimatedFoodItem> extractor) {
        return (float) items.stream().mapToDouble(extractor).sum();
    }

    private float toFloat(Object value) {
        return value instanceof Number number ? number.floatValue() : 0f;
    }

    private int toInt(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }
}
