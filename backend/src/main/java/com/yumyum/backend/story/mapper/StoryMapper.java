package com.yumyum.backend.story.mapper;

import com.yumyum.backend.story.domain.Story;
import com.yumyum.backend.story.domain.StoryMeal;
import com.yumyum.backend.story.query.StoryPhotoRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StoryMapper {
    void insert(Story story);
    void insertStoryMeals(@Param("storyId") Long storyId, @Param("items") List<StoryMeal> items);
    Story findById(Long id);
    List<Story> findByUser(@Param("userId") Long userId, @Param("cursor") Long cursor, @Param("limit") int limit);
    List<StoryPhotoRow> findPhotosByStoryIds(@Param("storyIds") List<Long> storyIds);
    void delete(Long id);

    // 사용자의 스토리 총 개수를 조회한다.
    long countByUser(@Param("userId") Long userId);
}
