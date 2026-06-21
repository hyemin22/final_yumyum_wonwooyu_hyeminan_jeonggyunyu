package com.yumyum.backend.recommendation.ai;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

@Getter
@RequiredArgsConstructor
public class InsightResult {

    private final List<String> keywords;
    private final String insight;
}
