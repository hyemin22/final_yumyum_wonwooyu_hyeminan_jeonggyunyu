package com.yumyum.backend.meal.mapper;

import com.yumyum.backend.meal.domain.Food;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FoodMapper {
    List<Food> search(@Param("q") String q, @Param("cursor") Long cursor, @Param("limit") int limit);
    Food findById(Long id);
}
