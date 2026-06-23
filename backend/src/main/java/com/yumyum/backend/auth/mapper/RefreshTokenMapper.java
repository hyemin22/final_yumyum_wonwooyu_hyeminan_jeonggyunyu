package com.yumyum.backend.auth.mapper;

import com.yumyum.backend.auth.domain.RefreshToken;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface RefreshTokenMapper {
    void insert(RefreshToken refreshToken);
    RefreshToken findByToken(String token);
    int consume(String token);
    void deleteByToken(String token);
    void deleteByFamilyId(@Param("familyId") String familyId, @Param("userId") Long userId);
    void deleteByUserId(Long userId);
    void deleteExpired();
}
