package com.yumyum.backend.auth.mapper;

import com.yumyum.backend.auth.domain.RefreshToken;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RefreshTokenMapper {
    void insert(RefreshToken refreshToken);
    RefreshToken findByToken(String token);
    void deleteByToken(String token);
    void deleteByUserId(Long userId);
}
