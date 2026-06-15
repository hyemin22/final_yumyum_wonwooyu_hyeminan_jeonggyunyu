package com.yumyum.backend.chat.ai;

public interface ChatAnswerer {

    /**
     * 레시피 컨텍스트와 대화 이력을 바탕으로 사용자 질문에 대한 답변을 생성한다.
     */
    String answer(ChatContext context);
}
