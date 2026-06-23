package com.yumyum.backend.profile.dto;

import lombok.Getter;

// 마이페이지 허브 집계 — 내 사진·영상·저장·스토리 각 개수.
@Getter
public class MySummaryResponse {

    private final long photos;
    private final long videos;
    private final long saved;
    private final long stories;

    public MySummaryResponse(long photos, long videos, long saved, long stories) {
        this.photos = photos;
        this.videos = videos;
        this.saved = saved;
        this.stories = stories;
    }
}
