package com.ddu.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ddu.domain.entity.Address;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

@Mapper
public interface AddressMapper extends BaseMapper<Address> {
    Address selectAddressWithRegionById(@Param("addressId") Long addressId);
    List<Address> selectAddressWithRegionByIds(@Param("addressIds") Collection<Long> addressIds);
}
