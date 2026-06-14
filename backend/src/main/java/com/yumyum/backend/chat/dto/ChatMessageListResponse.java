package com.yumyum.backend.chat.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

import java.util.List;

@Getter
public class ChatMessageListResponse {

    private final List<ChatMessageResponse> items;

    @JsonProperty("next_cursor")
    private final String nextCursor;

    // 현재 페이지의 대화 내역과 다음 페이지 커서를 응답으로 구성한다
    public ChatMessageListResponse(List<ChatMessageResponse> items, String nextCursor) {
        this.items = List.copyOf(items);
        this.nextCursor = nextCursor;
    }
}
