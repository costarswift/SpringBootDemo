package com.ddu.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ddu.user.entity.User;
import com.ddu.user.mapper.UserMapper;
import com.ddu.user.service.IUserService;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class UserService implements IUserService {

    @Autowired
    private UserMapper userMapper;

    @Override
    public List<User> selectBatchIds(List<Long> ids) {
        return userMapper.selectBatchIds(ids);
    }

    @Override
    public User getUserById(Long id) {
        return userMapper.selectById(id);
    }

    @Override
    public boolean saveUser(User user) {
        user.setDeleteFlag("N");
        return userMapper.insert(user) > 0;
    }

    @Override
    public boolean updateUser(User user) {
        return userMapper.updateById(user) > 0;
    }

    @Override
    public boolean deleteUser(Long id) {
        User user = userMapper.selectById(id);
        user.setDeleteFlag("Y");
        return userMapper.updateById(user) > 0;
    }

    @Override
    public IPage<User> getUserPage(int pageNum, int pageSize) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("id");
        return userMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }
}
