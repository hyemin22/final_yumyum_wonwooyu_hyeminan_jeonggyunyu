package com.yumyum.backend.auth.mapper;

import com.yumyum.backend.auth.domain.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserMapper {
    void insert(User user);
    User findById(Long id);
    void updateProfile(User user);
    void updateBody(User user);
    void updateGoal(User user);
    void completeOnboarding(@Param("id") Long id);
    void softDelete(@Param("id") Long id);
}
