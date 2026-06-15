package com.yumyum.backend.chat.mapper;

import com.yumyum.backend.chat.domain.ChatSession;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ChatSessionMapper {
    ChatSession findByUserAndRecipe(@Param("userId") Long userId, @Param("recipeId") Long recipeId);
    ChatSession findById(Long id);
    void insert(ChatSession session);
}
