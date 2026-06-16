package com.yumyum.backend.story.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;

// 스토리에 담긴 끼니 한 건 + 세로 스택 표시 순서. (story_id는 insert 시 파라미터로 전달)
@Getter
@AllArgsConstructor
public class StoryMeal {
    private final Long mealEntryId;
    private final int orderIdx;
}
