package com.yumyum.backend.meal.query;

import com.yumyum.backend.meal.support.MealPhotoCursor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class MealPhotoListQuery {

    private final Long userId;
    private final MealPhotoCursor cursor;
    private final int limit;
}
