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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// GMS(SSAFY AI 게이트웨이)를 통해 오늘 추천 키워드와 이번 주(월요일~어제) 인사이트를 생성한다.
// GmsChatAnswerer·GmsRecipeExtractor와 동일한 RestClient 호출 + content JSON 파싱 패턴을 따른다.
@Slf4j
@Component
public class GmsInsightAdvisor {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String model;
    private final int maxTokens;

    public GmsInsightAdvisor(RestClient gmsRestClient,
                              ObjectMapper objectMapper,
                              @Value("${gms.model}") String model,
                              @Value("${gms.max-tokens}") int maxTokens) {
        this.restClient = gmsRestClient;
        this.objectMapper = objectMapper;
        this.model = model;
        this.maxTokens = maxTokens;
    }

    public InsightResult generate(InsightContext context) {
        String jsonContent;
        try {
            Map<String, Object> response = restClient.post()
                    .uri("/chat/completions")
                    .body(Map.of(
                            "model", model,
                            "max_tokens", maxTokens,
                            "messages", List.of(
                                    Map.of("role", "system", "content", SYSTEM_PROMPT),
                                    Map.of("role", "user", "content", buildUserPrompt(context)))))
                    .retrieve()
                    .body(Map.class);

            jsonContent = extractContent(response);
        } catch (RestClientException e) {
            log.error("GMS 호출 실패", e);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }

        return parseResult(jsonContent);
    }

    private static final String SYSTEM_PROMPT = """
            너는 식단 코치 AI야.
            아래 사용자의 이번 주 영양 요약과 오늘 부족한 영양소를 분석해서
            다음 JSON 형식으로만 응답해. 다른 텍스트는 포함하지 마.
            [매우 중요] 응답 내용(keywords, insight)은 원본 텍스트에 외국어나 한자가 포함되어 있더라도 절대 그대로 출력하지 말고, 무조건 100% 한국어로만 번역/작성해서 응답해.

            {
              "keywords": ["오늘 추천 검색 키워드 3개, 한 단어"],
              "insight": "이번 주 식습관에 대한 1~2문장 인사이트"
            }

            이번 주 기록이 없거나 너무 적어 분석할 데이터가 없으면 keywords는 빈 배열로 두고,
            insight에는 "아직 기록이 부족해요" 같은 안내 문구를 담아.
            """;

    private String buildUserPrompt(InsightContext context) {
        StringBuilder prompt = new StringBuilder("이번 주 일간 영양 요약:\n");
        for (DailySummary day : context.getSummaries()) {
            prompt.append("- %s: %dkcal, 탄 %.1fg, 단 %.1fg, 지 %.1fg, 균형점수 %s\n".formatted(
                    day.getDay(), day.getKcalTotal(), day.getCarbG(), day.getProteinG(), day.getFatG(),
                    day.getBalanceScore() == null ? "없음" : day.getBalanceScore().toString()));
        }
        prompt.append("\n오늘 부족한 영양소 키워드: ")
                .append(context.getDeficitKeyword() == null ? "없음(목표 미설정 또는 기록 없음)" : context.getDeficitKeyword());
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
    @SuppressWarnings("unchecked")
    private InsightResult parseResult(String content) {
        String cleaned = content.strip()
                .replaceFirst("^```(?:json)?\\s*", "")
                .replaceFirst("```\\s*$", "");

        Map<String, Object> parsed;
        try {
            parsed = objectMapper.readValue(cleaned, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            log.error("GMS 인사이트 응답이 JSON 형식이 아닙니다: {}", content, e);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }

        List<String> keywords = new ArrayList<>((List<String>) parsed.getOrDefault("keywords", List.of()));
        Object insight = parsed.get("insight");
        // keywords는 비어있을 수 있다(예: 신규 유저·이번 주 기록 없음) — insight 문구만 있으면 정상 응답으로 본다.
        if (!(insight instanceof String text) || text.isBlank()) {
            log.error("GMS 인사이트 응답에 insight가 없습니다: {}", parsed);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
        return new InsightResult(keywords, text);
    }
}
