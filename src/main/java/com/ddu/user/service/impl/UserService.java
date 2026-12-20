package com.ddu.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ddu.user.dto.AddressRequest;
import com.ddu.user.dto.CreateUserRequest;
import com.ddu.user.dto.UpdateUserRequest;
import com.ddu.user.entity.Address;
import com.ddu.user.entity.User;
import com.ddu.user.exception.NotFoundException;
import com.ddu.user.mapper.AddressMapper;
import com.ddu.user.mapper.UserMapper;
import com.ddu.user.service.IUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Service
public class UserService implements IUserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private static final int MAX_PAGE_SIZE = 100;

    private final UserMapper userMapper;
    private final AddressMapper addressMapper;

    public UserService(UserMapper userMapper, AddressMapper addressMapper) {
        this.userMapper = userMapper;
        this.addressMapper = addressMapper;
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
        return userMapper.selectUserWithAddressByIds(ids);
    }

    @Override
    public User getUserById(Long id) {
        User user = userMapper.selectUserWithAddressById(id);
        if (user == null) {
            throw new NotFoundException("User not found: " + id);
        }
        return user;
    }

    @Override
    @Transactional
    public boolean saveUser(CreateUserRequest request) {
        validateAddress(request.address());
        User user = new User();
        user.setName(request.name());
        user.setPhone(request.phone());
        user.setBirthday(request.birthday());
        user.setEmail(request.email());
        user.setIdentityNumber(request.identityNumber());
        user.setDeleteFlag("N");
        LocalDateTime now = LocalDateTime.now();
        user.setCreateTime(now);
        user.setUpdateTime(now);
        if (userMapper.insert(user) <= 0) {
            throw new IllegalStateException("Failed to create user");
        }
        if (request.address() != null && request.address().isAddressNoneEmpty()) {
            if (user.getUserId() == null) {
                throw new IllegalStateException("Created user has no generated ID");
            }
            Address address = toAddress(request.address());
            address.setParentId(user.getUserId());
            address.setDeleteFlag("N");
            address.setCreateTime(now);
            address.setUpdateTime(now);
            if (addressMapper.insert(address) <= 0) {
                throw new IllegalStateException("Failed to create address");
            }
            if (address.getAddressId() == null) {
                throw new IllegalStateException("Created address has no generated ID");
            }
            LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(User::getUserId, user.getUserId())
                    .set(User::getAddressId, address.getAddressId());
            if (userMapper.update(null, wrapper) <= 0) {
                throw new IllegalStateException("Failed to link address to user");
            }
        }
        return true;
    }

    @Override
    @Transactional
    public boolean updateUser(Long id, UpdateUserRequest request) {
        validateAddress(request.address());
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new NotFoundException("User not found: " + id);
        }
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getUserId, id);
        if (request.name() != null) {
            wrapper.set(User::getName, request.name());
        }
        if (request.phone() != null) {
            wrapper.set(User::getPhone, request.phone());
        }
        if (request.birthday() != null) {
            wrapper.set(User::getBirthday, request.birthday());
        }
        if (request.email() != null) {
            wrapper.set(User::getEmail, request.email());
        }
        if (request.identityNumber() != null) {
            wrapper.set(User::getIdentityNumber, request.identityNumber());
        }
        Long addressToClear = null;
        if (request.address() == null || request.address().isAddressAllEmpty()) {
            addressToClear = user.getAddressId();
            if (addressToClear != null) {
                wrapper.set(User::getAddressId, null);
            }
        } else if (request.address() != null) {
            Address address = user.getAddressId() == null
                    ? null
                    : addressMapper.selectById(user.getAddressId());
            if (address == null) {
                address = toAddress(request.address());
                address.setParentId(user.getUserId());
                address.setDeleteFlag("N");
                LocalDateTime now = LocalDateTime.now();
                address.setCreateTime(now);
                address.setUpdateTime(now);
                if (addressMapper.insert(address) <= 0) {
                    throw new IllegalStateException("Failed to create address");
                }
                if (address.getAddressId() == null) {
                    throw new IllegalStateException("Created address has no generated ID");
                }
                wrapper.set(User::getAddressId, address.getAddressId());
            } else {
                if (!updateAddress(address, request.address())) {
                    throw new IllegalStateException("Failed to update address");
                }
            }
        }
        wrapper.set(User::getUpdateTime, LocalDateTime.now());
        if (userMapper.update(null, wrapper) <= 0) {
            throw new IllegalStateException("Failed to update user");
        }
        if (addressToClear != null) {
            if (addressMapper.deleteById(addressToClear) <= 0) {
                throw new IllegalStateException("Failed to logically delete cleared address");
            }
        }
        return true;
    }

    @Override
    @Transactional
    public boolean deleteUser(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new NotFoundException("User not found: " + id);
        }
        if (userMapper.deleteById(id) <= 0) {
            throw new IllegalStateException("Failed to delete user");
        }
        if (user.getAddressId() != null) {
            Long usageCount = userMapper.selectCount(new LambdaQueryWrapper<User>()
                    .eq(User::getAddressId, user.getAddressId()));
            if (usageCount == null || usageCount == 0) {
                if (addressMapper.deleteById(user.getAddressId()) <= 0) {
                    throw new IllegalStateException("Failed to logically delete user's address");
                }
            }
        }
        return true;
    }

    @Override
    public IPage<User> getUserPage(int pageNum, int pageSize) {
        int safePageNum = Math.max(pageNum, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);
        return userMapper.selectUserWithAddressPage(
                new Page<>(safePageNum, safePageSize));
    }

    private Address toAddress(AddressRequest request) {
        Address address = new Address();
        applyAddress(address, request);
        return address;
    }

    private void applyAddress(Address address, AddressRequest request) {
        address.setProvinceCode(request.provinceCode());
        address.setCityCode(request.cityCode());
        address.setDistrictCode(request.districtCode());
        address.setStreetCode(request.streetCode());
        address.setDetailAddr(request.detailAddr());
    }

    private boolean updateAddress(Address address, AddressRequest request) {
        LambdaUpdateWrapper<Address> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Address::getAddressId, address.getAddressId())
                .set(Address::getProvinceCode, request.provinceCode())
                .set(Address::getCityCode, request.cityCode())
                .set(Address::getDistrictCode, request.districtCode())
                .set(Address::getStreetCode, request.streetCode())
                .set(Address::getDetailAddr, request.detailAddr())
                .set(Address::getUpdateTime, LocalDateTime.now());
        return addressMapper.update(null, wrapper) > 0;
    }

    private void validateAddress(AddressRequest request) {
        if (request != null) {
            request.validateRegionCodes();
        }
    }
}
