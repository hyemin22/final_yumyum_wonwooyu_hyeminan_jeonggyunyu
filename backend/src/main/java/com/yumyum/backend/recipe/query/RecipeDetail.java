package com.yumyum.backend.recipe.query;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class RecipeDetail {

    private Long id;
    private Long uploaderUserId;
    private String title;
    private String source;
    private String sourceUrl;
    private Integer durationSec;
    private String thumbnailUrl;
    private Integer kcal;
    private Float carbG;
    private Float proteinG;
    private Float fatG;
    private Integer cookMinutes;
    private String difficulty;
    private Integer saveCount;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long uploaderId;
    private String uploaderNickname;
    private String uploaderAvatarUrl;
}
