package com.yumyum.backend.story.mapper;

import com.yumyum.backend.story.domain.Story;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StoryMapper {
    Story findById(Long id);
    List<Story> findByUser(@Param("userId") Long userId, @Param("cursor") Long cursor, @Param("limit") int limit);
    void delete(Long id);
}
