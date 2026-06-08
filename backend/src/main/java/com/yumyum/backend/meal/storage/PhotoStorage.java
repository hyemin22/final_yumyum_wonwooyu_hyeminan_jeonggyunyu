package com.yumyum.backend.meal.storage;

import org.springframework.web.multipart.MultipartFile;

public interface PhotoStorage {
    String store(MultipartFile photo);
}
