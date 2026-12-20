package com.ddu.user.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.ddu.user.dto.AddressRequest;
import com.ddu.user.dto.CreateUserRequest;
import com.ddu.user.dto.UpdateUserRequest;
import com.ddu.user.entity.Address;
import com.ddu.user.entity.User;
import com.ddu.user.exception.NotFoundException;
import com.ddu.user.mapper.AddressMapper;
import com.ddu.user.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.apache.ibatis.builder.MapperBuilderAssistant;

import java.util.Collections;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @BeforeAll
    static void initializeUserTableMetadata() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        GlobalConfigUtils.setGlobalConfig(configuration, GlobalConfigUtils.defaults());
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), User.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), Address.class);
    }

    @Mock
    private UserMapper userMapper;

    @Mock
    private AddressMapper addressMapper;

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
        when(userMapper.selectUserWithAddressById(99L)).thenReturn(null);

        assertThrows(NotFoundException.class, () -> userService.getUserById(99L));
    }

    @Test
    void shouldPopulateAddressRegionNamesWhenGettingUser() {
        User user = new User();
        user.setUserId(1L);
        user.setAddressId(22L);
        Address address = new Address();
        address.setAddressId(22L);
        address.setProvinceCode("01");
        address.setCityCode("02");
        address.setDistrictCode("03");
        address.setStreetCode("04");
        address.setProvinceName("Province");
        address.setCityName("City");
        address.setDistrictName("District");
        address.setStreetName("Street");
        user.setAddress(address);
        when(userMapper.selectUserWithAddressById(1L)).thenReturn(user);

        User result = userService.getUserById(1L);

        assertEquals("Province", result.getAddress().getProvinceName());
        assertEquals("City", result.getAddress().getCityName());
        assertEquals("District", result.getAddress().getDistrictName());
        assertEquals("Street", result.getAddress().getStreetName());
    }

    @Test
    void shouldCreateUserFromDto() {
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        when(userMapper.insert(any(User.class))).thenReturn(1);

        boolean saved = userService.saveUser(
                new CreateUserRequest("Alice", "123456789", null,
                        "alice@example.com", null, null));

        assertTrue(saved);
        verify(userMapper).insert(captor.capture());
        assertEquals("Alice", captor.getValue().getName());
        assertEquals("123456789", captor.getValue().getPhone());
        assertEquals("N", captor.getValue().getDeleteFlag());
        assertNull(captor.getValue().getAddressId());
        assertEquals(captor.getValue().getCreateTime(), captor.getValue().getUpdateTime());
        assertNotNull(captor.getValue().getCreateTime());
        verifyNoInteractions(addressMapper);
    }

    @Test
    void shouldCreateUserWithAddressInSameOperation() {
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            ((User) invocation.getArgument(0)).setUserId(11L);
            return 1;
        });
        when(addressMapper.insert(any(Address.class))).thenAnswer(invocation -> {
            ((Address) invocation.getArgument(0)).setAddressId(22L);
            return 1;
        });
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        ArgumentCaptor<Address> addressCaptor = ArgumentCaptor.forClass(Address.class);
        when(userMapper.update(eq(null), any())).thenReturn(1);

        assertTrue(userService.saveUser(new CreateUserRequest(
                "Alice", "123456789", null, null, null,
                new AddressRequest("01", "02", "03", "04", "Main St"))));

        InOrder inOrder = inOrder(userMapper, addressMapper);
        inOrder.verify(userMapper).insert(userCaptor.capture());
        inOrder.verify(addressMapper).insert(addressCaptor.capture());
        inOrder.verify(userMapper).update(eq(null), any());
        assertEquals(11L, addressCaptor.getValue().getParentId());
        assertEquals(11L, userCaptor.getValue().getUserId());
    }

    @Test
    void shouldTreatEmptyAddressAsNoAddressWhenCreatingUser() {
        when(userMapper.insert(any(User.class))).thenReturn(1);
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

        assertTrue(userService.saveUser(new CreateUserRequest(
                "Alice", "123456789", null, null, null,
                new AddressRequest(" ", null, null, null, ""))));

        verify(userMapper).insert(userCaptor.capture());
        assertNull(userCaptor.getValue().getAddressId());
        verifyNoInteractions(addressMapper);
    }

    @Test
    void shouldReplaceExistingAddressWhenUpdatingUser() {
        User user = new User();
        user.setUserId(1L);
        user.setAddressId(22L);
        when(userMapper.selectById(1L)).thenReturn(user);
        Address existingAddress = new Address();
        existingAddress.setAddressId(22L);
        existingAddress.setCityCode("original-city");
        when(addressMapper.selectById(22L)).thenReturn(existingAddress);
        when(addressMapper.update(eq(null), any())).thenReturn(1);
        when(userMapper.update(eq(null), any())).thenReturn(1);

        assertTrue(userService.updateUser(1L, new UpdateUserRequest(
                null, null, null, null, null,
                new AddressRequest("01", "02", "03", "04", "new detail"))));

        verify(addressMapper).update(eq(null), any());
    }

    @Test
    void shouldCreateAddressWhenUpdatingUserWithoutOne() {
        User user = new User();
        user.setUserId(1L);
        ArgumentCaptor<Address> addressCaptor = ArgumentCaptor.forClass(Address.class);
        when(userMapper.selectById(1L)).thenReturn(user);
        when(addressMapper.insert(any(Address.class))).thenAnswer(invocation -> {
            ((Address) invocation.getArgument(0)).setAddressId(22L);
            return 1;
        });
        when(userMapper.update(eq(null), any())).thenReturn(1);

        assertTrue(userService.updateUser(1L, new UpdateUserRequest(
                null, null, null, null, null,
                new AddressRequest("01", "02", "03", "04", "new detail"))));

        verify(addressMapper).insert(addressCaptor.capture());
        assertEquals(1L, addressCaptor.getValue().getParentId());
    }

    @Test
    void shouldRejectPartialAddressWhenUpdatingUser() {
        assertThrows(IllegalArgumentException.class, () -> userService.updateUser(
                1L, new UpdateUserRequest(null, null, null, null, null,
                        new AddressRequest("01", null, null, null, null))));

        verifyNoInteractions(userMapper, addressMapper);
    }

    @Test
    void shouldClearAddressWhenAllAddressFieldsAreEmpty() {
        User user = new User();
        user.setUserId(1L);
        user.setAddressId(22L);
        when(userMapper.selectById(1L)).thenReturn(user);
        when(userMapper.update(eq(null), any())).thenReturn(1);
        when(addressMapper.deleteById(22L)).thenReturn(1);

        assertTrue(userService.updateUser(1L, new UpdateUserRequest(
                null, null, null, null, null,
                new AddressRequest("", " ", null, null, null))));

        verify(userMapper).update(eq(null), any());
        verify(addressMapper).deleteById(22L);
    }

    @Test
    void shouldClampPageSize() {
        when(userMapper.selectUserWithAddressPage(any())).thenAnswer(invocation -> invocation.getArgument(0));

        IPage<User> page = userService.getUserPage(0, 500);

        assertEquals(1L, page.getCurrent());
        assertEquals(100L, page.getSize());
    }

    @Test
    void shouldLogicallyDeleteUserAndUnusedAddress() {
        User user = new User();
        user.setUserId(1L);
        user.setAddressId(22L);
        when(userMapper.selectById(1L)).thenReturn(user);
        when(userMapper.deleteById(1L)).thenReturn(1);
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(addressMapper.deleteById(22L)).thenReturn(1);

        assertTrue(userService.deleteUser(1L));

        verify(userMapper).deleteById(1L);
        verify(addressMapper).deleteById(22L);
    }

    @Test
    void shouldKeepAddressUsedByAnotherUserWhenDeletingUser() {
        User user = new User();
        user.setUserId(1L);
        user.setAddressId(22L);
        when(userMapper.selectById(1L)).thenReturn(user);
        when(userMapper.deleteById(1L)).thenReturn(1);
        when(userMapper.selectCount(any())).thenReturn(1L);

        assertTrue(userService.deleteUser(1L));

        verify(userMapper).deleteById(1L);
        verify(addressMapper, org.mockito.Mockito.never()).deleteById(any());
    }

}
