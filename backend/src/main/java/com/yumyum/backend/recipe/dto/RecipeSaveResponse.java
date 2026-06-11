package com.yumyum.backend.recipe.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

@Getter
public class RecipeSaveResponse {

    @JsonProperty("is_saved")
    private final boolean saved;

    @JsonProperty("save_count")
    private final int saveCount;

    // 레시피의 사용자별 저장 상태와 현재 저장 수를 응답으로 구성한다.
    public RecipeSaveResponse(boolean saved, int saveCount) {
        this.saved = saved;
        this.saveCount = saveCount;
    }
}
