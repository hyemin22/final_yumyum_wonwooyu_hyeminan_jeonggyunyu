package com.yumyum.backend.auth.mapper;

import com.yumyum.backend.auth.domain.PasswordResetToken;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PasswordResetTokenMapper {
    void insert(PasswordResetToken token);
    PasswordResetToken findByTokenHash(@Param("tokenHash") String tokenHash);
    void markUsed(@Param("tokenHash") String tokenHash);
    void deleteByUserId(@Param("userId") Long userId);
}
