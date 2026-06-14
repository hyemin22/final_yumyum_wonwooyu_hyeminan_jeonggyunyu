package com.yumyum.backend.story.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class Story {
    private Long id;
    private Long userId;
    private String kind;
    private String status;
    private String renderedUrl;
    private LocalDateTime createdAt;
}
