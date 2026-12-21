package com.ddu.domain.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.ddu.interfaces.dto.AddressRequest;
import com.ddu.domain.entity.Address;
import com.ddu.domain.entity.User;
import com.ddu.commom.exception.NotFoundException;
import com.ddu.infrastructure.mapper.AddressMapper;
import com.ddu.infrastructure.mapper.UserMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AddressServiceTest {

    @BeforeAll
    static void initializeUserTableMetadata() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        GlobalConfigUtils.setGlobalConfig(configuration, GlobalConfigUtils.defaults());
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), User.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), Address.class);
    }

    @Mock
    private AddressMapper addressMapper;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private AddressService addressService;

    @Test
    void shouldPopulateRegionNamesWhenGettingAddress() {
        Address address = new Address();
        address.setProvinceCode("01");
        address.setCityCode("02");
        address.setDistrictCode("03");
        address.setStreetCode("04");
        address.setProvinceName("Province");
        address.setCityName("City");
        address.setDistrictName("District");
        address.setStreetName("Street");
        when(addressMapper.selectAddressWithRegionById(1L)).thenReturn(address);

        Address result = addressService.getAddressById(1L);

        assertEquals("Province", result.getProvinceName());
        assertEquals("City", result.getCityName());
        assertEquals("District", result.getDistrictName());
        assertEquals("Street", result.getStreetName());
    }

    @Test
    void shouldThrowForMissingAddress() {
        when(addressMapper.selectAddressWithRegionById(99L)).thenReturn(null);

        assertThrows(NotFoundException.class, () -> addressService.getAddressById(99L));
    }

    @Test
    void shouldPreventDeletingAddressAssignedToUser() {
        when(addressMapper.selectById(1L)).thenReturn(new Address());
        when(userMapper.selectCount(any())).thenReturn(1L);

        assertThrows(IllegalArgumentException.class, () -> addressService.deleteAddress(1L));
    }

    @Test
    void shouldRejectSavingAddressWithPartialRegionCodes() {
        assertThrows(IllegalArgumentException.class, () -> addressService.saveAddress(
                new AddressRequest("01", "02", null, null, "Somewhere")));
    }

    @Test
    void shouldClearAddressAndDetachUsersWhenAllFieldsAreEmpty() {
        when(addressMapper.selectById(1L)).thenReturn(new Address());
        when(userMapper.update(eq(null), any())).thenReturn(1);
        when(addressMapper.deleteById(1L)).thenReturn(1);

        assertTrue(addressService.updateAddress(1L,
                new AddressRequest("", " ", null, null, null)));

        verify(userMapper).update(eq(null), any());
        verify(addressMapper).deleteById(1L);
    }

    @Test
    void shouldLogicallyDeleteUnassignedAddress() {
        when(addressMapper.selectById(1L)).thenReturn(new Address());
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(addressMapper.deleteById(1L)).thenReturn(1);

        addressService.deleteAddress(1L);

        verify(addressMapper).deleteById(1L);
    }

}
