package com.yumyum.backend.auth.mapper;

import com.yumyum.backend.auth.domain.AuthIdentity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AuthIdentityMapper {
    void insert(AuthIdentity authIdentity);
    AuthIdentity findByProviderAndEmail(@Param("provider") String provider, @Param("email") String email);
    AuthIdentity findByProviderAndProviderUid(@Param("provider") String provider, @Param("providerUid") String providerUid);
    AuthIdentity findByUserIdAndProvider(@Param("userId") Long userId, @Param("provider") String provider);
    int updatePasswordHash(@Param("userId") Long userId, @Param("provider") String provider, @Param("passwordHash") String passwordHash);
}
