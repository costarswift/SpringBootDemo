package com.ddu.domain.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ddu.domain.entity.User;
import com.ddu.interfaces.dto.CreateUserRequest;
import com.ddu.interfaces.dto.UpdateUserRequest;

import java.util.List;

public interface IUserService {

    List<User> selectBatchIds(List<Long> ids);
    User getUserById(Long id);
    boolean saveUser(CreateUserRequest request);
    boolean generateIdentityNumber(Long id);
    boolean updateUser(Long id, UpdateUserRequest request);
    boolean deleteUser(Long id);
    IPage<User> getUserPage(int pageNum, int pageSize);
}
