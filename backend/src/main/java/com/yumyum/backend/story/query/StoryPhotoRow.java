package com.yumyum.backend.story.query;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// story_meal + meal_entry 조인 결과. photoKey는 meal_entry.photo_url(S3 key) → 응답 시 presigned URL로 변환.
@Getter
@Setter
@NoArgsConstructor
public class StoryPhotoRow {
    private Long storyId;
    private Long mealEntryId;
    private String photoKey;
    private int orderIdx;
}
