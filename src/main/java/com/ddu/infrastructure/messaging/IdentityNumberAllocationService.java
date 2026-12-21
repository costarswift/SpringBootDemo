package com.ddu.infrastructure.messaging;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ddu.domain.entity.User;
import com.ddu.infrastructure.mapper.UserMapper;
import org.apache.commons.lang3.StringUtils;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Service
public class IdentityNumberAllocationService {

    private static final Logger log = LoggerFactory.getLogger(IdentityNumberAllocationService.class);
    private static final int MAX_SEQUENCE = 999;

    private final UserMapper userMapper;
    private final RedissonClient redissonClient;

    public IdentityNumberAllocationService(UserMapper userMapper, RedissonClient redissonClient) {
        this.userMapper = userMapper;
        this.redissonClient = redissonClient;
    }

    @Transactional
    public boolean generateIfMissing(
            Long userId, String districtCode, LocalDate birthday, Integer gender) {
        if (userId == null || userId < 1) {
            throw new IllegalArgumentException("Identity generation requires a valid user ID");
        }
        IdentityNumberGenerator.validateInputs(districtCode, birthday, gender);

        String identityPrefix = districtCode + birthday.format(DateTimeFormatter.BASIC_ISO_DATE);
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("Identity generation requires an active transaction");
        }

        RLock lock = redissonClient.getLock(identityPrefix);
        lock.lock();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (lock.isHeldByCurrentThread()) {
                    lock.unlock();
                } else {
                    log.warn("Identity allocation lock ownership lost for {}", identityPrefix);
                }
            }
        });

        User user = userMapper.selectById(userId);
        if (user == null) {
            log.warn("Skipping identity generation for missing user {}", userId);
            return false;
        }
        if (StringUtils.isNotEmpty(user.getIdentityNumber())) {
            return true;
        }

        int sequence = userMapper.selectMaxIdentitySequence(identityPrefix) + 1;
        if (sequence % 2 != gender % 2) {
            sequence++;
        }
        String identityNumber = null;
        while (sequence <= MAX_SEQUENCE) {
            String candidate = IdentityNumberGenerator.generate(
                    districtCode, birthday, sequence, gender);
            if (userMapper.countByIdentityNumber(candidate) == 0) {
                identityNumber = candidate;
                break;
            }
            sequence += 2;
        }
        if (identityNumber == null) {
            throw new IllegalStateException(
                    "No available identity sequence for prefix " + identityPrefix);
        }

        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getUserId, userId)
                .set(User::getIdentityNumber, identityNumber);
        if (userMapper.update(null, wrapper) <= 0) {
            throw new IllegalStateException("Failed to save generated identity number");
        }
        return true;
    }
}
