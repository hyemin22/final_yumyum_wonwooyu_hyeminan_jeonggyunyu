package com.yumyum.backend.chat.ai;

import org.springframework.stereotype.Component;

// 실제 AI 연동 전 임시 구현 — 레시피 제목을 활용한 고정 응답 반환. 연동 시 이 빈만 교체하면 됨
@Component
public class StubChatAnswerer implements ChatAnswerer {

    @Override
    public String answer(ChatContext context) {
        return "'%s' 레시피에 대해 궁금한 점을 도와드릴게요. \"%s\"에 대한 답변을 준비 중입니다."
                .formatted(context.getRecipeTitle(), context.getQuestion());
    }
}
