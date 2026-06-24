package com.yumyum.backend.profile.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

// 마이페이지 허브 집계 — 내 사진·영상·저장·스토리 각 개수 및 연속 기록.
@Getter
public class MySummaryResponse {

    @JsonProperty("photo_count")
    private final long photos;

    @JsonProperty("video_count")
    private final long videos;

    @JsonProperty("saved_count")
    private final long saved;

    @JsonProperty("story_count")
    private final long stories;

    @JsonProperty("streak_days")
    private final int streakDays;

    public MySummaryResponse(long photos, long videos, long saved, long stories, int streakDays) {
        this.photos = photos;
        this.videos = videos;
        this.saved = saved;
        this.stories = stories;
        this.streakDays = streakDays;
    }
}
