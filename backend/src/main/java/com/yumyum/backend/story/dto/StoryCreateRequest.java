package com.yumyum.backend.story.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class StoryCreateRequest {

    @NotBlank
    private String kind; // today, weekly

    @NotEmpty
    @Size(max = 3)
    @JsonProperty("photo_ids")
    private List<Long> photoIds;

    @NotNull
    private LocalDate date;
}
