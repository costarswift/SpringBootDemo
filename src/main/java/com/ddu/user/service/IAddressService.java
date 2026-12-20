package com.ddu.user.service;

import com.ddu.user.dto.AddressRequest;
import com.ddu.user.entity.Address;

public interface IAddressService {

    Address getAddressById(Long id);
    boolean saveAddress(AddressRequest request);
    boolean updateAddress(Long id, AddressRequest request);
    boolean deleteAddress(Long id);
}
