package com.ddu.infrastructure.messaging;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ddu.domain.entity.Address;
import com.ddu.domain.entity.User;
import com.ddu.infrastructure.mapper.AddressMapper;
import com.ddu.infrastructure.mapper.UserMapper;
import com.ddu.interfaces.dto.AddressRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
public class UserAddressMessageListener {

    private static final Logger log = LoggerFactory.getLogger(UserAddressMessageListener.class);

    private final AddressMapper addressMapper;
    private final UserMapper userMapper;

    public UserAddressMessageListener(AddressMapper addressMapper, UserMapper userMapper) {
        this.addressMapper = addressMapper;
        this.userMapper = userMapper;
    }

    @RabbitListener(queues = "${app.rabbitmq.user-address-queue}")
    @Transactional
    public void createAddress(UserAddressMessage message) {
        if (message.userId() == null || message.userId() < 1) {
            throw new IllegalArgumentException("Address message must contain a valid user ID");
        }
        AddressRequest request = new AddressRequest(
                message.provinceCode(),
                message.cityCode(),
                message.districtCode(),
                message.streetCode(),
                message.detailAddr());
        request.validateRegionCodes();
        if (!request.isAddressNoneEmpty()) {
            throw new IllegalArgumentException("Address message must contain a complete address");
        }

        User user = userMapper.selectById(message.userId());
        if (user == null) {
            log.warn("Skipping address creation for missing user {}", message.userId());
            return;
        }
        if (user.getAddressId() != null) {
            return;
        }

        Address address = new Address();
        address.setParentId(message.userId());
        address.setProvinceCode(message.provinceCode());
        address.setCityCode(message.cityCode());
        address.setDistrictCode(message.districtCode());
        address.setStreetCode(message.streetCode());
        address.setDetailAddr(message.detailAddr());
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

        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getUserId, message.userId())
                .isNull(User::getAddressId)
                .set(User::getAddressId, address.getAddressId());
        if (userMapper.update(null, wrapper) <= 0) {
            throw new IllegalStateException("Failed to link address to user");
        }
    }
}
