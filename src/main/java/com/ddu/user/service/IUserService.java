package com.ddu.user.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ddu.user.entity.User;
import com.ddu.user.dto.CreateUserRequest;
import com.ddu.user.dto.UpdateUserRequest;

import java.util.List;

public interface IUserService {

    List<User> selectBatchIds(List<Long> ids);
    User getUserById(Long id);
    boolean saveUser(CreateUserRequest request);
    boolean updateUser(Long id, UpdateUserRequest request);
    boolean deleteUser(Long id);
    IPage<User> getUserPage(int pageNum, int pageSize);
}
