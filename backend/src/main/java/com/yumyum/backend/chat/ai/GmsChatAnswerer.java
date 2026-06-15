package com.yumyum.backend.chat.ai;

import com.yumyum.backend.chat.domain.ChatMessage;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// GMS(SSAFY AI 게이트웨이)를 통해 OpenAI gpt-4o-mini로 답변을 생성한다.
@Primary
@Slf4j
@Component
public class GmsChatAnswerer implements ChatAnswerer {

    // chat_message.content 컬럼이 MySQL TEXT(최대 65,535 byte)라 그 한도를 응답 검증 기준으로 쓴다.
    private static final int MAX_CONTENT_BYTES = 65_535;

    private final RestClient restClient;
    private final String model;
    private final int maxTokens;

    public GmsChatAnswerer(RestClient gmsRestClient,
                           @Value("${gms.model}") String model,
                           @Value("${gms.max-tokens}") int maxTokens) {
        this.restClient = gmsRestClient;
        this.model = model;
        this.maxTokens = maxTokens;
    }

    @Override
    public String answer(ChatContext context) {
        try {
            Map<String, Object> response = restClient.post()
                    .uri("/chat/completions")
                    .body(Map.of(
                            "model", model,
                            "max_tokens", maxTokens,
                            "messages", buildMessages(context)))
                    .retrieve()
                    .body(Map.class);

            return extractContent(response);
        } catch (RestClientException e) {
            log.error("GMS 호출 실패", e);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
    }

    private List<Map<String, String>> buildMessages(ChatContext context) {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", buildSystemPrompt(context)));
        for (ChatMessage message : context.getHistory()) {
            messages.add(Map.of("role", message.getRole(), "content", message.getContent()));
        }
        return messages;
    }

    private String buildSystemPrompt(ChatContext context) {
        return """
                너는 레시피 '%s'에 대한 질문에 답하는 요리 도우미야.
                재료: %s
                조리 순서: %s
                위 레시피 정보를 참고해서 사용자 질문에 친절하고 간결하게 답변해.
                """.formatted(
                context.getRecipeTitle(),
                String.join(", ", context.getIngredients()),
                String.join(" / ", context.getSteps()));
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
        // content가 없거나(null) 빈 문자열이면, NOT NULL DB 제약으로 500이 나기 전에 502로 처리한다
        if (!(content instanceof String text) || text.isBlank()) {
            log.error("GMS 응답에 유효한 content가 없습니다: {}", response);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
        // content가 DB 컬럼(TEXT) 한도를 넘으면, 저장 시 500이 나기 전에 502로 처리한다
        int contentBytes = text.getBytes(StandardCharsets.UTF_8).length;
        if (contentBytes > MAX_CONTENT_BYTES) {
            log.error("GMS 응답이 저장 한도를 초과했습니다: {} byte (최대 {})", contentBytes, MAX_CONTENT_BYTES);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
        return text;
    }
}
