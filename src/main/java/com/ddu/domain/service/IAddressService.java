package com.ddu.domain.service;

import com.ddu.interfaces.dto.AddressRequest;
import com.ddu.domain.entity.Address;

public interface IAddressService {

    Address getAddressById(Long id);
    boolean saveAddress(AddressRequest request);
    boolean updateAddress(Long id, AddressRequest request);
    boolean deleteAddress(Long id);
}
