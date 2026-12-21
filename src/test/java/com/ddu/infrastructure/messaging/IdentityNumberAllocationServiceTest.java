package com.ddu.infrastructure.messaging;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.ddu.domain.entity.User;
import com.ddu.infrastructure.mapper.UserMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IdentityNumberAllocationServiceTest {

    @BeforeEach
    void initializeTransactionSynchronization() {
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void clearTransactionSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            completeTransactionSynchronization();
        }
    }

    private void completeTransactionSynchronization() {
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(sync -> sync.afterCompletion(TransactionSynchronization.STATUS_COMMITTED));
        TransactionSynchronizationManager.clearSynchronization();
    }

    @BeforeAll
    static void initializeUserTableMetadata() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        GlobalConfigUtils.setGlobalConfig(configuration, GlobalConfigUtils.defaults());
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), User.class);
    }

    @Mock
    private UserMapper userMapper;

    @Mock
    private RedissonClient redissonClient;

    @InjectMocks
    private IdentityNumberAllocationService allocationService;

    @Test
    void shouldGenerateAndSaveIdentityNumberForUser() {
        User user = new User();
        user.setUserId(12L);
        RLock lock = stubLock("11010119900101");
        when(userMapper.selectById(12L)).thenReturn(user);
        when(userMapper.selectMaxIdentitySequence("11010119900101")).thenReturn(0);
        String identityNumber = IdentityNumberGenerator.generate(
                "110101", LocalDate.of(1990, 1, 1), 1, 1);
        when(userMapper.countByIdentityNumber(identityNumber)).thenReturn(0);
        when(userMapper.update(eq(null), any())).thenReturn(1);

        allocationService.generateIfMissing(
                12L, "110101", LocalDate.of(1990, 1, 1), 1);

        completeTransactionSynchronization();
        verify(userMapper).countByIdentityNumber(identityNumber);
        verify(userMapper).update(eq(null), any());
        verify(lock).lock();
        verify(lock).unlock();
    }

    @Test
    void shouldIncrementSequenceWhenPreviousIdentityNumbersExist() {
        User user = new User();
        user.setUserId(12L);
        stubLock("11010119900102");
        when(userMapper.selectById(12L)).thenReturn(user);
        when(userMapper.selectMaxIdentitySequence("11010119900102")).thenReturn(1);
        String identityNumber = IdentityNumberGenerator.generate(
                "110101", LocalDate.of(1990, 1, 2), 3, 1);
        when(userMapper.countByIdentityNumber(identityNumber)).thenReturn(0);
        when(userMapper.update(eq(null), any())).thenReturn(1);

        allocationService.generateIfMissing(
                12L, "110101", LocalDate.of(1990, 1, 2), 1);

        verify(userMapper).countByIdentityNumber(identityNumber);
        verify(userMapper).update(eq(null), any());
    }

    @Test
    void shouldAllocateThreeDigitSequenceAfterNinetyNine() {
        User user = new User();
        user.setUserId(12L);
        stubLock("11010119900102");
        when(userMapper.selectById(12L)).thenReturn(user);
        when(userMapper.selectMaxIdentitySequence("11010119900102")).thenReturn(99);
        when(userMapper.countByIdentityNumber(
                IdentityNumberGenerator.generate(
                        "110101", LocalDate.of(1990, 1, 2), 101, 1))).thenReturn(0);
        when(userMapper.update(eq(null), any())).thenReturn(1);

        allocationService.generateIfMissing(
                12L, "110101", LocalDate.of(1990, 1, 2), 1);

        verify(userMapper).countByIdentityNumber(
                IdentityNumberGenerator.generate(
                        "110101", LocalDate.of(1990, 1, 2), 101, 1));
        verify(userMapper).update(eq(null), any());
    }

    @Test
    void shouldSkipAnAlreadyUsedCandidateAndTryNextSequence() {
        User user = new User();
        user.setUserId(12L);
        stubLock("11010119900101");
        when(userMapper.selectById(12L)).thenReturn(user);
        when(userMapper.selectMaxIdentitySequence("11010119900101")).thenReturn(0);
        String firstCandidate = IdentityNumberGenerator.generate(
                "110101", LocalDate.of(1990, 1, 1), 1, 1);
        String secondCandidate = IdentityNumberGenerator.generate(
                "110101", LocalDate.of(1990, 1, 1), 3, 1);
        String thirdCandidate = IdentityNumberGenerator.generate(
                "110101", LocalDate.of(1990, 1, 1), 5, 1);
        when(userMapper.countByIdentityNumber(firstCandidate)).thenReturn(1);
        when(userMapper.countByIdentityNumber(secondCandidate)).thenReturn(1);
        when(userMapper.countByIdentityNumber(thirdCandidate)).thenReturn(0);
        when(userMapper.update(eq(null), any())).thenReturn(1);

        allocationService.generateIfMissing(
                12L, "110101", LocalDate.of(1990, 1, 1), 1);

        verify(userMapper).countByIdentityNumber(firstCandidate);
        verify(userMapper).countByIdentityNumber(secondCandidate);
        verify(userMapper).countByIdentityNumber(thirdCandidate);
        verify(userMapper).update(eq(null), any());
    }

    @Test
    void shouldFailWhenAllTwoDigitSequencesAreExhausted() {
        User user = new User();
        user.setUserId(12L);
        stubLock("11010119900101");
        when(userMapper.selectById(12L)).thenReturn(user);
        when(userMapper.selectMaxIdentitySequence("11010119900101")).thenReturn(999);

        assertThrows(IllegalStateException.class, () -> allocationService.generateIfMissing(
                12L, "110101", LocalDate.of(1990, 1, 1), 1));

        verify(userMapper, never()).update(eq(null), any());
    }

    @Test
    void shouldNotOverwriteAnExistingIdentityNumber() {
        User user = new User();
        user.setUserId(12L);
        user.setIdentityNumber("already-set");
        stubLock("11010119900101");
        when(userMapper.selectById(12L)).thenReturn(user);

        allocationService.generateIfMissing(
                12L, "110101", LocalDate.of(1990, 1, 1), 1);

        verify(userMapper).selectById(12L);
        verify(userMapper, never()).update(eq(null), any());
    }

    @Test
    void shouldRejectMessagesWithoutValidIdentityInputs() {
        assertThrows(IllegalArgumentException.class,
                () -> allocationService.generateIfMissing(
                        12L, "123", LocalDate.of(1990, 1, 1), 1));

        verifyNoInteractions(userMapper, redissonClient);
    }

    private RLock stubLock(String identityPrefix) {
        RLock lock = mock(RLock.class);
        when(redissonClient.getLock(identityPrefix)).thenReturn(lock);
        when(lock.isHeldByCurrentThread()).thenReturn(true);
        return lock;
    }
}
