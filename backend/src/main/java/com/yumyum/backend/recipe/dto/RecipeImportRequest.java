package com.yumyum.backend.recipe.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RecipeImportRequest {

    /** 영상 소스 종류. 현재 "youtube"만 지원. */
    @NotBlank
    private String source;

    /** 영상 URL. */
    @NotBlank
    @JsonProperty("source_url")
    private String sourceUrl;
}
