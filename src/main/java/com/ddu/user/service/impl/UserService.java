package com.ddu.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ddu.user.dto.CreateUserRequest;
import com.ddu.user.dto.UpdateUserRequest;
import com.ddu.user.entity.User;
import com.ddu.user.exception.NotFoundException;
import com.ddu.user.mapper.UserMapper;
import com.ddu.user.service.IUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.List;
import java.time.LocalDateTime;

@Service
public class UserService implements IUserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private static final int MAX_PAGE_SIZE = 100;

    private final UserMapper userMapper;

    public UserService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public List<User> selectBatchIds(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            log.warn("invalid arguments...");
            return Collections.emptyList();
        }
        if (ids.size() > 1000) {
            throw new IllegalArgumentException("ids must contain at most 1000 entries");
        }
        if (ids.stream().anyMatch(id -> id == null || id < 1)) {
            throw new IllegalArgumentException("ids must contain only positive, non-null values");
        }
        return userMapper.selectBatchIds(ids);
    }

    @Override
    public User getUserById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new NotFoundException("User not found: " + id);
        }
        return user;
    }

    @Override
    public boolean saveUser(CreateUserRequest request) {
        User user = new User();
        user.setName(request.name());
        user.setAge(request.age());
        user.setEmail(request.email());
        user.setDeleteFlag("N");
        LocalDateTime now = LocalDateTime.now();
        user.setCreateTime(now);
        user.setUpdateTime(now);
        return userMapper.insert(user) > 0;
    }

    @Override
    public boolean updateUser(Long id, UpdateUserRequest request) {
        if (userMapper.selectById(id) == null) {
            throw new NotFoundException("User not found: " + id);
        }
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getId, id);
        if (request.name() != null) {
            wrapper.set(User::getName, request.name());
        }
        if (request.age() != null) {
            wrapper.set(User::getAge, request.age());
        }
        if (request.email() != null) {
            wrapper.set(User::getEmail, request.email());
        }
        wrapper.set(User::getUpdateTime, LocalDateTime.now());
        return userMapper.update(null, wrapper) > 0;
    }

    @Override
    public boolean deleteUser(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new NotFoundException("User not found: " + id);
        }
        return userMapper.deleteById(id) > 0;
    }

    @Override
    public IPage<User> getUserPage(int pageNum, int pageSize) {
        int safePageNum = Math.max(pageNum, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(User::getId);
        return userMapper.selectPage(new Page<>(safePageNum, safePageSize), wrapper);
    }
}
