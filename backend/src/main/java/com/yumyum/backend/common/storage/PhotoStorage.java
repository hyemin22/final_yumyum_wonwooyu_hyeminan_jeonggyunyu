package com.yumyum.backend.common.storage;

import org.springframework.web.multipart.MultipartFile;

public interface PhotoStorage {
    String store(MultipartFile photo, String keyPrefix);
    String toUrl(String key);
    void delete(String key);
}
