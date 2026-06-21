package com.yumyum.backend.recipe.domain;

import lombok.Getter;
import lombok.Setter;

/**
 * recipe 테이블 insert/update용 도메인 객체.
 * 조회는 RecipeDetail(query) 쪽을 사용한다.
 */
@Getter
@Setter
public class Recipe {

    private Long id;
    private Long uploaderUserId;
    private String source;         // "youtube"
    private String sourceUrl;
    private String title;          // 임시 제목 → import 완료 후 갱신
    private String status;         // processing / review / live / failed
    private String thumbnailUrl;
    private Integer durationSec;
    private Integer kcal;
    private Float carbG;
    private Float proteinG;
    private Float fatG;
    private Integer cookMinutes;
    private String difficulty;     // easy / medium / hard
}
