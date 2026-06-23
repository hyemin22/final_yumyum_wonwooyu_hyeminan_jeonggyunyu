package com.yumyum.backend.meal.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.meal.domain.MealEntry;
import lombok.Getter;

import java.time.LocalDateTime;

// 내 사진 갤러리 항목 — 분석완료(done) 끼니 사진과 그 시점 영양 스냅샷.
@Getter
public class MealPhotoResponse {

    private final Long id;

    @JsonProperty("photo_url")
    private final String photoUrl;

    private final String slot;

    @JsonProperty("slot_label")
    private final String slotLabel;

    @JsonProperty("eaten_at")
    private final LocalDateTime eatenAt;

    private final Integer kcal;

    @JsonProperty("carb_g")
    private final Float carbG;

    @JsonProperty("protein_g")
    private final Float proteinG;

    @JsonProperty("fat_g")
    private final Float fatG;

    private final String status;

    // 끼니 엔트리와 presigned URL을 갤러리 항목 응답으로 변환한다.
    public MealPhotoResponse(MealEntry entry, String photoUrl) {
        this.id = entry.getId();
        this.photoUrl = photoUrl;
        this.slot = entry.getSlot();
        this.slotLabel = entry.getSlotLabel();
        this.eatenAt = entry.getEatenAt();
        this.kcal = entry.getKcal();
        this.carbG = entry.getCarbG();
        this.proteinG = entry.getProteinG();
        this.fatG = entry.getFatG();
        this.status = entry.getStatus();
    }
}
