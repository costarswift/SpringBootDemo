package com.ddu.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ddu.user.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

@Mapper
public interface UserMapper extends BaseMapper<User> {
    User selectUserWithAddressById(@Param("userId") Long userId);
    List<User> selectUserWithAddressByIds(@Param("userIds") Collection<Long> userIds);
    IPage<User> selectUserWithAddressPage(IPage<User> page);
}
