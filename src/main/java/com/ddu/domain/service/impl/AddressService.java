package com.ddu.domain.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ddu.interfaces.dto.AddressRequest;
import com.ddu.domain.entity.Address;
import com.ddu.domain.entity.User;
import com.ddu.commom.exception.NotFoundException;
import com.ddu.infrastructure.mapper.AddressMapper;
import com.ddu.infrastructure.mapper.UserMapper;
import com.ddu.domain.service.IAddressService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AddressService implements IAddressService {

    private final AddressMapper addressMapper;
    private final UserMapper userMapper;

    public AddressService(AddressMapper addressMapper, UserMapper userMapper) {
        this.addressMapper = addressMapper;
        this.userMapper = userMapper;
    }

    @Override
    public Address getAddressById(Long id) {
        Address address = addressMapper.selectAddressWithRegionById(id);
        if (address == null) {
            throw new NotFoundException("Address not found: " + id);
        }
        return address;
    }

    @Override
    public boolean saveAddress(AddressRequest request) {
        request.validateRegionCodes();
        Address address = toAddress(request);
        address.setDeleteFlag("N");
        LocalDateTime now = LocalDateTime.now();
        address.setCreateTime(now);
        address.setUpdateTime(now);
        if (addressMapper.insert(address) <= 0) {
            throw new IllegalStateException("Failed to create address");
        }
        return true;
    }

    @Override
    @Transactional
    public boolean updateAddress(Long id, AddressRequest request) {
        request.validateRegionCodes();
        if (addressMapper.selectById(id) == null) {
            throw new NotFoundException("Address not found: " + id);
        }
        if (StringUtils.isAllBlank(request.provinceCode(), request.cityCode(), request.districtCode(),
                                   request.streetCode(), request.detailAddr())) {
            return clearAddress(id);
        }
        LambdaUpdateWrapper<Address> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Address::getAddressId, id)
                .set(Address::getProvinceCode, request.provinceCode())
                .set(Address::getCityCode, request.cityCode())
                .set(Address::getDistrictCode, request.districtCode())
                .set(Address::getStreetCode, request.streetCode())
                .set(Address::getDetailAddr, request.detailAddr())
                .set(Address::getUpdateTime, LocalDateTime.now());
        if (addressMapper.update(null, wrapper) <= 0) {
            throw new IllegalStateException("Failed to update address");
        }
        return true;
    }

    @Override
    @Transactional
    public boolean deleteAddress(Long id) {
        if (addressMapper.selectById(id) == null) {
            throw new NotFoundException("Address not found: " + id);
        }
        Long usageCount = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getAddressId, id));
        if (usageCount != null && usageCount > 0) {
            throw new IllegalArgumentException("Address is assigned to a user: " + id);
        }
        if (addressMapper.deleteById(id) <= 0) {
            throw new IllegalStateException("Failed to logically delete address");
        }
        return true;
    }

    private Address toAddress(AddressRequest request) {
        Address address = new Address();
        address.setProvinceCode(request.provinceCode());
        address.setCityCode(request.cityCode());
        address.setDistrictCode(request.districtCode());
        address.setStreetCode(request.streetCode());
        address.setDetailAddr(request.detailAddr());
        return address;
    }

    private boolean clearAddress(Long id) {
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getAddressId, id)
                .set(User::getAddressId, null)
                .set(User::getUpdateTime, LocalDateTime.now());
        userMapper.update(null, wrapper);
        if (addressMapper.deleteById(id) <= 0) {
            throw new IllegalStateException("Failed to logically delete cleared address");
        }
        return true;
    }

}
