package com.ddu.infrastructure.messaging;

public record UserAddressMessage(
        Long userId,
        String provinceCode,
        String cityCode,
        String districtCode,
        String streetCode,
        String detailAddr
) {
}
