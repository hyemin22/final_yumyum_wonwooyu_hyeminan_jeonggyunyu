package com.yumyum.backend.story.renderer;

import java.util.List;

public interface StoryRenderer {

    /**
     * 소재 사진(presigned URL, 최대 3장)으로 9:16 스토리 이미지를 합성해 S3에 저장하고,
     * 저장된 객체의 S3 key를 반환한다. (응답 시 presigned URL로 변환됨)
     */
    String render(List<String> photoUrls);
}
