package com.yumyum.backend.recommendation.mapper;

import com.yumyum.backend.recipe.query.RecipeListItem;
import com.yumyum.backend.recommendation.query.RecommendationQuery;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface RecommendationMapper {

    // 부족 매크로 키워드와 일치하는 태그·제목의 공개 레시피를 인기순으로 조회한다.
    List<RecipeListItem> findRecommendedRecipes(RecommendationQuery query);

    // 키워드 매칭 없이 공개 레시피를 인기순으로 조회한다(콜드스타트·매칭 결과 없음 폴백용).
    List<RecipeListItem> findPopularFallback(RecommendationQuery query);
}
