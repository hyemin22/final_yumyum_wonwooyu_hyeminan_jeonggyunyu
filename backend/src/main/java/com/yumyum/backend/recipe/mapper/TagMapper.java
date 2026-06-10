package com.yumyum.backend.recipe.mapper;

import com.yumyum.backend.recipe.query.TagCount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TagMapper {

    // 전체 공개 레시피를 기준으로 사용 횟수가 많은 태그를 조회한다
    List<TagCount> findPopularTags(@Param("limit") int limit);
}
