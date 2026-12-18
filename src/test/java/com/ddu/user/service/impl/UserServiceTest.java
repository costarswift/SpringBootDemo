package com.ddu.user.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ddu.user.dto.CreateUserRequest;
import com.ddu.user.entity.User;
import com.ddu.user.exception.NotFoundException;
import com.ddu.user.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserService userService;

    @Test
    void shouldReturnEmptyListForEmptyBatch() {
        assertTrue(userService.selectBatchIds(Collections.emptyList()).isEmpty());
    }

    @Test
    void shouldRejectBatchWithInvalidIds() {
        List<Long> ids = new ArrayList<>();
        ids.add(1L);
        ids.add(null);
        assertThrows(IllegalArgumentException.class,
                () -> userService.selectBatchIds(ids));
    }

    @Test
    void shouldThrowForMissingUser() {
        when(userMapper.selectById(99L)).thenReturn(null);

        assertThrows(NotFoundException.class, () -> userService.getUserById(99L));
    }

    @Test
    void shouldCreateUserFromDto() {
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        when(userMapper.insert(any(User.class))).thenReturn(1);

        boolean saved = userService.saveUser(
                new CreateUserRequest("Alice", 30, "alice@example.com"));

        assertTrue(saved);
        verify(userMapper).insert(captor.capture());
        assertEquals("Alice", captor.getValue().getName());
        assertEquals("N", captor.getValue().getDeleteFlag());
        assertEquals(captor.getValue().getCreateTime(), captor.getValue().getUpdateTime());
        assertNotNull(captor.getValue().getCreateTime());
    }

    @Test
    void shouldClampPageSize() {
        when(userMapper.selectPage(any(), any())).thenAnswer(invocation -> invocation.getArgument(0));

        IPage<User> page = userService.getUserPage(0, 500);

        assertEquals(1L, page.getCurrent());
        assertEquals(100L, page.getSize());
    }

    @Test
    void shouldUseLogicalDeleteById() {
        User user = new User();
        user.setId(1L);
        when(userMapper.selectById(1L)).thenReturn(user);
        when(userMapper.deleteById(1L)).thenReturn(1);

        assertTrue(userService.deleteUser(1L));
    }
}
