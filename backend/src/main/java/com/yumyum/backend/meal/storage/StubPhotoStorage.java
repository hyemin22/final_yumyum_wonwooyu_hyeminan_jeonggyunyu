package com.yumyum.backend.meal.storage;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

// 실제 S3 연동 전 임시 구현 — 업로드하지 않고 placeholder URL만 반환. 연동 시 이 빈만 교체하면 됨
@Component
public class StubPhotoStorage implements PhotoStorage {

    @Override
    public String store(MultipartFile photo) {
        return "https://stub-storage.local/meal-photos/" + UUID.randomUUID() + ".jpg";
    }
}
