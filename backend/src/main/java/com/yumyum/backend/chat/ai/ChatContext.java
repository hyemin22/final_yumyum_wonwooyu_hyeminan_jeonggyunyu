package com.yumyum.backend.chat.ai;

import com.yumyum.backend.chat.domain.ChatMessage;
import lombok.Getter;

import java.util.List;

@Getter
public class ChatContext {

    private final String recipeTitle;
    private final List<String> ingredients;
    private final List<String> steps;
    private final List<ChatMessage> history;

    public ChatContext(
            String recipeTitle,
            List<String> ingredients,
            List<String> steps,
            List<ChatMessage> history) {
        this.recipeTitle = recipeTitle;
        this.ingredients = ingredients;
        this.steps = steps;
        this.history = history;
    }

    // 대화 이력의 마지막 메시지(현재 질문)를 반환한다.
    public String getQuestion() {
        return history.get(history.size() - 1).getContent();
    }
}
