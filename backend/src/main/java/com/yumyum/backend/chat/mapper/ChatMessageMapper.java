package com.yumyum.backend.chat.mapper;

import com.yumyum.backend.chat.domain.ChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ChatMessageMapper {
    List<ChatMessage> findBySession(@Param("sessionId") Long sessionId, @Param("cursor") Long cursor, @Param("limit") int limit);
    List<ChatMessage> findRecentBySession(@Param("sessionId") Long sessionId, @Param("limit") int limit);
    void insert(ChatMessage message);
}
