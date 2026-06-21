package com.yumyum.backend.recommendation.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class Insight {

    private Long userId;
    private String scope;
    private String content;
    private LocalDateTime updatedAt;
}
