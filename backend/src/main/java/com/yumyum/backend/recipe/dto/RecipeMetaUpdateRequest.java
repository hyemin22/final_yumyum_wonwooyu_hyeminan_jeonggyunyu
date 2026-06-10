package com.yumyum.backend.recipe.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class RecipeMetaUpdateRequest {

    @Size(max = 255)
    private String title;

    @Valid
    private List<
            @NotBlank
            @Size(max = 50)
            String> tags;
}
