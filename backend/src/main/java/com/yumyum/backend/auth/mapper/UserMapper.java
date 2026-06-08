package com.yumyum.backend.auth.mapper;

import com.yumyum.backend.auth.domain.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper {
    void insert(User user);
    User findById(Long id);
}
