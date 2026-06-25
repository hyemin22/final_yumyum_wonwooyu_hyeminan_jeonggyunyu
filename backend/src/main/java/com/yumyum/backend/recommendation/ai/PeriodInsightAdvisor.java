package com.yumyum.backend.recommendation.ai;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.statistics.domain.DailySummary;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

// 단일 기간(오늘 또는 이번 달) 영양 인사이트를 GMS로 생성한다.
// GmsInsightAdvisor와 동일한 RestClient 호출 + content JSON 파싱 패턴을 따르되, 출력은 한 문장이다.
// scope=daily(오늘)·scope=monthly(이번 달 1일~어제) 양쪽에서 periodLabel만 바꿔 재사용한다.
@Slf4j
@Component
public class PeriodInsightAdvisor {

    // 인사이트는 1~2문장 — 비정상적으로 긴 응답이 카드 UI를 깨거나 content(TEXT) 저장을 부풀리지 않게 상한에서 자른다.
    private static final int MAX_INSIGHT_LENGTH = 150;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String model;
    private final int maxTokens;

    public PeriodInsightAdvisor(RestClient gmsRestClient,
                                 ObjectMapper objectMapper,
                                 @Value("${gms.model}") String model,
                                 @Value("${gms.max-tokens}") int maxTokens) {
        this.restClient = gmsRestClient;
        this.objectMapper = objectMapper;
        this.model = model;
        this.maxTokens = maxTokens;
    }

    private static final String SYSTEM_PROMPT = """
            너는 식단 코치 AI야.
            아래 사용자의 {period} 영양 요약을 분석해서 1~2문장 인사이트를 다음 JSON 형식으로만 응답해. 다른 텍스트는 포함하지 마.
            [매우 중요] 인사이트(insight) 내용은 외국어나 한자가 섞이지 않도록 무조건 100% 한국어로만 작성해서 응답해.

            {
              "insight": "1~2문장 인사이트"
            }

            기록이 없거나 너무 적으면 "아직 기록이 부족해요" 같은 안내·격려 문구를 담아.
            """;

    public String generate(String periodLabel, List<DailySummary> summaries) {
        String jsonContent;
        try {
            Map<String, Object> response = restClient.post()
                    .uri("/chat/completions")
                    .body(Map.of(
                            "model", model,
                            "max_tokens", maxTokens,
                            "messages", List.of(
                                    Map.of("role", "system", "content", SYSTEM_PROMPT.replace("{period}", String.valueOf(periodLabel))),
                                    Map.of("role", "user", "content", buildUserPrompt(summaries)))))
                    .retrieve()
                    .body(Map.class);

            jsonContent = extractContent(response);
        } catch (RestClientException e) {
            log.error("GMS 호출 실패", e);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }

        return parseResult(jsonContent);
    }

    private String buildUserPrompt(List<DailySummary> summaries) {
        StringBuilder prompt = new StringBuilder("일별 영양 요약:\n");
        if (summaries.isEmpty()) {
            prompt.append("- 기록 없음\n");
        } else {
            for (DailySummary day : summaries) {
                prompt.append("- %s: %dkcal, 탄 %.1fg, 단 %.1fg, 지 %.1fg, 균형점수 %s\n".formatted(
                        day.getDay(), day.getKcalTotal(), day.getCarbG(), day.getProteinG(), day.getFatG(),
                        day.getBalanceScore() == null ? "없음" : day.getBalanceScore().toString()));
            }
        }
        return prompt.toString();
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
    private String parseResult(String content) {
        String cleaned = content.strip()
                .replaceFirst("^```(?:json)?\\s*", "")
                .replaceFirst("```\\s*$", "");

        Map<String, Object> parsed;
        try {
            parsed = objectMapper.readValue(cleaned, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            log.error("GMS 기간 인사이트 응답이 JSON 형식이 아닙니다: {}", content, e);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }

        Object value = parsed.get("insight");
        if (!(value instanceof String text) || text.isBlank()) {
            log.error("GMS 기간 인사이트 응답에 insight가 없습니다: {}", parsed);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
        return truncate(text.strip());
    }

    // 상한을 넘으면 말줄임표로 자른다(정상 응답은 1~2문장이라 거의 타지 않는 안전장치).
    private String truncate(String text) {
        if (text.length() <= MAX_INSIGHT_LENGTH) {
            return text;
        }
        return text.substring(0, MAX_INSIGHT_LENGTH - 1).stripTrailing() + "…";
    }
}
