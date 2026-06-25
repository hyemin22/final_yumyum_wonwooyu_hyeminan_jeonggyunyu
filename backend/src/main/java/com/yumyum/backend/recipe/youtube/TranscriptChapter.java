package com.yumyum.backend.recipe.youtube;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TranscriptChapter {
    @JsonProperty("start_sec")
    private Integer startSec;

    @JsonProperty("end_sec")
    private Integer endSec;

    private String title;
}
