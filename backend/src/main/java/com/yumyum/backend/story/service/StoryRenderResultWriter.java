package com.yumyum.backend.story.service;

import com.yumyum.backend.story.mapper.StoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// StoryRenderService.render()는 트랜잭션 없이 렌더(외부 작업)를 수행하고,
// 그 결과를 DB에 반영하는 부분만 이 클래스의 별도 트랜잭션에서 처리한다.
@Component
@RequiredArgsConstructor
public class StoryRenderResultWriter {

    private final StoryMapper storyMapper;

    @Transactional
    public void markDone(Long storyId, String renderedKey) {
        storyMapper.updateStatus(storyId, "done", renderedKey);
    }

    @Transactional
    public void markFailed(Long storyId) {
        storyMapper.updateStatus(storyId, "failed", null);
    }
}
