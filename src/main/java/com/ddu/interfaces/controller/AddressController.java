package com.ddu.interfaces.controller;

import com.ddu.interfaces.dto.AddressRequest;
import com.ddu.domain.entity.Address;
import com.ddu.domain.service.IAddressService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/addresses")
@Validated
@RequiredArgsConstructor
public class AddressController {

    private final IAddressService addressService;

    @GetMapping("/{id}")
    public Address getAddressById(@PathVariable @Min(1) Long id) {
        return addressService.getAddressById(id);
    }

    @PostMapping
    public boolean saveAddress(@Valid @RequestBody AddressRequest request) {
        return addressService.saveAddress(request);
    }

    @PutMapping("/{id}")
    public boolean updateAddress(@PathVariable @Min(1) Long id,
                                 @Valid @RequestBody AddressRequest request) {
        return addressService.updateAddress(id, request);
    }

    @DeleteMapping("/{id}")
    public boolean deleteAddress(@PathVariable @Min(1) Long id) {
        return addressService.deleteAddress(id);
    }
}
