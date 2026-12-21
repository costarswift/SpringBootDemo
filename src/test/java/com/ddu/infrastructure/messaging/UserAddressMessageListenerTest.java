package com.ddu.infrastructure.messaging;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.ddu.domain.entity.Address;
import com.ddu.domain.entity.User;
import com.ddu.infrastructure.mapper.AddressMapper;
import com.ddu.infrastructure.mapper.UserMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAddressMessageListenerTest {

    @BeforeAll
    static void initializeTableMetadata() {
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
    private UserAddressMessageListener listener;

    @Test
    void shouldPersistAddressAndLinkItToUser() {
        User user = new User();
        user.setUserId(11L);
        when(userMapper.selectById(11L)).thenReturn(user);
        when(addressMapper.insert(any(Address.class))).thenAnswer(invocation -> {
            ((Address) invocation.getArgument(0)).setAddressId(22L);
            return 1;
        });
        when(userMapper.update(eq(null), any())).thenReturn(1);
        ArgumentCaptor<Address> addressCaptor = ArgumentCaptor.forClass(Address.class);

        listener.createAddress(new UserAddressMessage(11L, "01", "02", "03", "04", "Main St"));

        verify(addressMapper).insert(addressCaptor.capture());
        assertEquals(11L, addressCaptor.getValue().getParentId());
        assertEquals("01", addressCaptor.getValue().getProvinceCode());
        assertEquals("Main St", addressCaptor.getValue().getDetailAddr());
        verify(userMapper).update(eq(null), any());
    }

    @Test
    void shouldIgnoreRedeliveredMessageWhenUserAlreadyHasAddress() {
        User user = new User();
        user.setUserId(11L);
        user.setAddressId(22L);
        when(userMapper.selectById(11L)).thenReturn(user);

        listener.createAddress(new UserAddressMessage(11L, "01", "02", "03", "04", "Main St"));

        verifyNoInteractions(addressMapper);
    }

    @Test
    void shouldSkipMessageWhenUserHasBeenDeleted() {
        when(userMapper.selectById(11L)).thenReturn(null);

        listener.createAddress(new UserAddressMessage(11L, "01", "02", "03", "04", "Main St"));

        verifyNoInteractions(addressMapper);
    }

    @Test
    void shouldRejectIncompleteAddressMessage() {
        assertThrows(IllegalArgumentException.class,
                () -> listener.createAddress(new UserAddressMessage(11L, "01", null, null, null, null)));

        verifyNoInteractions(userMapper, addressMapper);
    }
}
