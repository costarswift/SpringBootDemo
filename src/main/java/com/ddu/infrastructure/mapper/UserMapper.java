package com.ddu.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ddu.domain.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

@Mapper
public interface UserMapper extends BaseMapper<User> {
    User selectUserWithAddressById(@Param("userId") Long userId);
    List<User> selectUserWithAddressByIds(@Param("userIds") Collection<Long> userIds);
    IPage<User> selectUserWithAddressPage(IPage<User> page);
    int selectMaxIdentitySequence(@Param("identityPrefix") String identityPrefix);
    int countByIdentityNumber(@Param("identityNumber") String identityNumber);
}
