package com.yumyum.backend.story.renderer;

import org.springframework.stereotype.Component;

import java.util.List;

// 실제 9:16 이미지 합성 연동 전 임시 구현 — 고정 placeholder key 반환. 연동 시 이 빈만 교체하면 됨
@Component
public class StubStoryRenderer implements StoryRenderer {

    private static final String PLACEHOLDER_KEY = "stories/stub-rendered.png";

    @Override
    public String render(List<String> photoUrls) {
        return PLACEHOLDER_KEY;
    }
}
