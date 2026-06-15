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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// GMS(SSAFY AI 게이트웨이)를 통해 OpenAI gpt-4o-mini로 답변을 생성한다.
@Primary
@Slf4j
@Component
public class GmsChatAnswerer implements ChatAnswerer {

    private final RestClient restClient;
    private final String model;

    public GmsChatAnswerer(RestClient gmsRestClient, @Value("${gms.model}") String model) {
        this.restClient = gmsRestClient;
        this.model = model;
    }

    @Override
    public String answer(ChatContext context) {
        try {
            Map<String, Object> response = restClient.post()
                    .uri("/chat/completions")
                    .body(Map.of(
                            "model", model,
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
        return text;
    }
}
