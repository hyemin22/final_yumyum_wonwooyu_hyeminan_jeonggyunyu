package com.yumyum.backend.story.service;

import com.yumyum.backend.story.renderer.StoryRenderer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class StoryRenderService {

    private final StoryRenderer storyRenderer;
    private final StoryRenderResultWriter resultWriter;

    // 트랜잭션 없이 실행 — DB 반영은 resultWriter의 별도 트랜잭션에서 처리
    @Async
    public void render(Long storyId, List<String> photoUrls) {
        try {
            String renderedKey = storyRenderer.render(photoUrls);
            resultWriter.markDone(storyId, renderedKey);
        } catch (Exception e) {
            log.error("스토리 렌더 실패: storyId={}", storyId, e);
            resultWriter.markFailed(storyId);
            throw new IllegalStateException("스토리 렌더 실패: storyId=" + storyId, e);
        }
    }
}
