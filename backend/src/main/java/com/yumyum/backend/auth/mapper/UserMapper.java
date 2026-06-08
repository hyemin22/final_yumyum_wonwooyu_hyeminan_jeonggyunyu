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

    // 탈퇴(soft delete) 유예기간 내 계정 복구 판단을 위해 deleted_at 무관하게 조회
    User findByIdIncludingDeleted(Long id);

    // 계정 복구: deleted_at = NULL (탈퇴 취소)
    void restore(Long id);
}
