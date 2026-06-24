package com.yumyum.backend.meal.mapper;

import com.yumyum.backend.meal.domain.Food;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FoodMapper {
    List<Food> search(@Param("q") String q, @Param("cursor") Long cursor, @Param("limit") int limit);

    // prefix가 못 잡는 중간어 일치(이름 어디든 q 포함)를 채운다. exclude는 이미 prefix로 잡힌 id.
    List<Food> searchContains(@Param("q") String q, @Param("exclude") List<Long> exclude, @Param("limit") int limit);

    Food findById(Long id);

    // 시맨틱 검색 결과(food.id 목록)를 한 번에 조회한다. 반환 순서는 보장되지 않아 호출부에서 점수순 재정렬한다.
    List<Food> findByIds(@Param("ids") List<Long> ids);
}
