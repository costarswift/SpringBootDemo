package com.ddu.domain.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ddu.interfaces.dto.AddressRequest;
import com.ddu.interfaces.dto.CreateUserRequest;
import com.ddu.interfaces.dto.UpdateUserRequest;
import com.ddu.domain.entity.Address;
import com.ddu.domain.entity.User;
import com.ddu.commom.exception.NotFoundException;
import com.ddu.infrastructure.mapper.AddressMapper;
import com.ddu.infrastructure.mapper.UserMapper;
import com.ddu.infrastructure.messaging.IdentityNumberAllocationService;
import com.ddu.infrastructure.messaging.UserAddressMessage;
import com.ddu.infrastructure.messaging.UserIdentityMessage;
import com.ddu.domain.service.IUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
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
    private final ApplicationEventPublisher eventPublisher;
    private final IdentityNumberAllocationService identityNumberAllocationService;

    public UserService(UserMapper userMapper, AddressMapper addressMapper,
                       ApplicationEventPublisher eventPublisher,
                       IdentityNumberAllocationService identityNumberAllocationService) {
        this.userMapper = userMapper;
        this.addressMapper = addressMapper;
        this.eventPublisher = eventPublisher;
        this.identityNumberAllocationService = identityNumberAllocationService;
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
        validateIdentityDistrictCode(request);
        User user = new User();
        user.setName(request.name());
        validateGender(request.gender());
        user.setGender(request.gender());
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
            AddressRequest address = request.address();
            eventPublisher.publishEvent(new UserAddressMessage(
                    user.getUserId(),
                    address.provinceCode(),
                    address.cityCode(),
                    address.districtCode(),
                    address.streetCode(),
                    address.detailAddr()));
        }
        if (user.getIdentityNumber() == null
                && request.birthday() != null
                && request.gender() != null
                && request.address() != null
                && request.address().districtCode() != null) {
            eventPublisher.publishEvent(new UserIdentityMessage(
                    user.getUserId(),
                    request.address().districtCode(),
                    request.birthday(),
                    request.gender()));
        }
        return true;
    }

    @Override
    @Transactional
    public boolean generateIdentityNumber(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new NotFoundException("User not found: " + id);
        }
        if (user.getBirthday() == null) {
            throw new IllegalArgumentException("User birthday is required to generate an identity number");
        }
        if (user.getGender() == null) {
            throw new IllegalArgumentException("User gender is required to generate an identity number");
        }
        if (user.getAddressId() == null) {
            throw new IllegalArgumentException("User district code is required to generate an identity number");
        }
        Address address = addressMapper.selectById(user.getAddressId());
        if (address == null || address.getDistrictCode() == null) {
            throw new IllegalArgumentException("User district code is required to generate an identity number");
        }
        return identityNumberAllocationService.generateIfMissing(
                user.getUserId(), address.getDistrictCode(), user.getBirthday(), user.getGender());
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
        if (request.gender() != null) {
            validateGender(request.gender());
            wrapper.set(User::getGender, request.gender());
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

    private void validateGender(Integer gender) {
        if (gender != null && gender != 0 && gender != 1 && gender != 2 && gender != 9) {
            throw new IllegalArgumentException("gender must be one of 0, 1, 2, or 9");
        }
    }

    private void validateIdentityDistrictCode(CreateUserRequest request) {
        if (request.identityNumber() == null
                && request.birthday() != null
                && request.gender() != null
                && request.address() != null
                && request.address().districtCode() != null
                && !request.address().districtCode().matches("\\d{6}")) {
            throw new IllegalArgumentException("districtCode must contain exactly 6 digits");
        }
    }
}
