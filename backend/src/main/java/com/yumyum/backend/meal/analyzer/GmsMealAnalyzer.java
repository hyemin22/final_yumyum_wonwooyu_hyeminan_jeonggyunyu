package com.yumyum.backend.meal.analyzer;

import com.fasterxml.jackson.databind.JsonNode;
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

            모든 텍스트 필드는 반드시 한국어로 작성해. 음식명이 외국 음식이거나
            영어 표기가 더 흔하더라도 한국어 음식명(예: "삶은 돼지고기 수육")으로 번역해서 써.

            {
              "is_food": 음식 사진이면 true, 아니면 false,
              "items": [
                {
                  "name": "음식명(한국어)",
                  "grams": 추정 섭취량(g, 숫자),
                  "kcal": 칼로리(정수),
                  "carb_g": 탄수화물(g, 소수),
                  "protein_g": 단백질(g, 소수),
                  "fat_g": 지방(g, 소수)
                }
              ]
            }
            """;

    // meal_food_item.name이 VARCHAR(100)이라 그 한도를 응답 검증 기준으로 쓴다.
    private static final int MAX_NAME_LENGTH = 100;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final PhotoStorage photoStorage;
    private final String model;
    private final int maxTokens;

    public GmsMealAnalyzer(RestClient gmsRestClient,
                            ObjectMapper objectMapper,
                            PhotoStorage photoStorage,
                            @Value("${gms.meal-model:gpt-4o}") String model,
                            @Value("${gms.meal-max-tokens}") int maxTokens) {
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
            // 5xx·timeout·네트워크 오류는 재시도하면 성공할 수 있으므로, 잘못된 응답 내용과 구분해
            // MealAnalysisService가 backoff 재시도를 판단할 수 있게 별도 예외로 던진다.
            log.error("GMS 호출 실패", e);
            throw new TransientGmsException(e);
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
        Map<String, Object> choice;
        Object content;
        try {
            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
            choice = choices.get(0);
            Map<String, Object> message = (Map<String, Object>) choice.get("message");
            content = message.get("content");
        } catch (RuntimeException e) {
            log.error("GMS 응답 파싱 실패: {}", response, e);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
        // 항목이 많아 출력이 잘리면(finish_reason=length) JSON이 중간에 끊겨 파싱 실패로 이어지므로,
        // 그 전에 명확한 실패로 분류한다.
        if ("length".equals(choice.get("finish_reason"))) {
            log.error("GMS 응답이 max_tokens로 잘렸습니다(finish_reason=length): {}", response);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
        if (!(content instanceof String text) || text.isBlank()) {
            log.error("GMS 응답에 유효한 content가 없습니다: {}", response);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
        return text;
    }

    // 응답이 ```json 코드블록으로 감싸져 오는 경우를 대비해 펜스를 제거하고 JSON으로 파싱한다.
    private MealAnalysisResult parseResult(String content) {
        String cleaned = content.strip()
                .replaceFirst("^```(?:json)?\\s*", "")
                .replaceFirst("```\\s*$", "");

        JsonNode root;
        try {
            root = objectMapper.readTree(cleaned);
        } catch (Exception e) {
            log.error("GMS 분석 응답이 JSON 형식이 아닙니다: {}", content, e);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }

        JsonNode isFood = root.get("is_food");
        if (isFood == null || !isFood.isBoolean() || !isFood.asBoolean()) {
            log.warn("음식 사진으로 인식되지 않았습니다: {}", root);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }

        JsonNode rawItems = root.get("items");
        if (rawItems == null || !rawItems.isArray() || rawItems.isEmpty()) {
            log.error("GMS 분석 응답에 items가 없습니다: {}", root);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }

        List<EstimatedFoodItem> items = new ArrayList<>();
        for (JsonNode raw : rawItems) {
            items.add(parseItem(raw));
        }

        // 항목별 kcal은 검증을 거쳐 int 범위 안이지만, 항목 수가 많을 때 합계가 int 범위를
        // 넘는지는 long으로 누적해 확인한 뒤에야 안전하게 narrowing 한다.
        long kcal = items.stream().mapToLong(item -> (long) item.getKcal()).sum();
        if (kcal > Integer.MAX_VALUE) {
            log.error("GMS 분석 응답의 kcal 합계가 비정상적으로 큽니다: {}", root);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
        float carbG = sumFloat(items, EstimatedFoodItem::getCarbG);
        float proteinG = sumFloat(items, EstimatedFoodItem::getProteinG);
        float fatG = sumFloat(items, EstimatedFoodItem::getFatG);

        return new MealAnalysisResult((int) kcal, carbG, proteinG, fatG, items);
    }

    // 모델이 결측·null·비숫자·범위초과 값을 주면 0으로 대체하지 않고 분석 실패로 처리한다.
    // 그렇지 않으면 잘못된 값이 "분석 실패"가 아니라 0/음수 끼니로 done 처리돼 통계까지 오염된다.
    private EstimatedFoodItem parseItem(JsonNode item) {
        String name = requireName(item.get("name"));
        float grams = requirePositive(item.get("grams"), "grams");
        int kcal = requireNonNegativeInt(item.get("kcal"), "kcal");
        float carbG = requireNonNegative(item.get("carb_g"), "carb_g");
        float proteinG = requireNonNegative(item.get("protein_g"), "protein_g");
        float fatG = requireNonNegative(item.get("fat_g"), "fat_g");
        return new EstimatedFoodItem(name, grams, kcal, carbG, proteinG, fatG);
    }

    private String requireName(JsonNode node) {
        if (node == null || !node.isTextual()) {
            throw invalidField("name", node);
        }
        String name = node.asText().strip();
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            throw invalidField("name", node);
        }
        return name;
    }

    private float requirePositive(JsonNode node, String field) {
        double value = requireNumber(node, field);
        if (value <= 0) {
            throw invalidField(field, node);
        }
        return (float) value;
    }

    private float requireNonNegative(JsonNode node, String field) {
        double value = requireNumber(node, field);
        if (value < 0) {
            throw invalidField(field, node);
        }
        return (float) value;
    }

    // intValue()는 int 범위를 넘는 값을 음수로 wrap하므로, narrowing 전에 long·double로 범위를 확인한다.
    private int requireNonNegativeInt(JsonNode node, String field) {
        double value = requireNumber(node, field);
        if (value < 0 || value > Integer.MAX_VALUE) {
            throw invalidField(field, node);
        }
        return (int) value;
    }

    // 숫자 타입(JsonNode#isNumber)만 허용한다 — "310"처럼 숫자처럼 보이는 문자열은 의도적으로 거부한다.
    private double requireNumber(JsonNode node, String field) {
        if (node == null || !node.isNumber()) {
            throw invalidField(field, node);
        }
        return node.asDouble();
    }

    private BusinessException invalidField(String field, JsonNode node) {
        log.error("GMS 분석 응답의 {} 값이 올바르지 않습니다: {}", field, node);
        return new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
    }

    private float sumFloat(List<EstimatedFoodItem> items, java.util.function.ToDoubleFunction<EstimatedFoodItem> extractor) {
        return (float) items.stream().mapToDouble(extractor).sum();
    }
}
