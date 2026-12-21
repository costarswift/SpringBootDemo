package com.ddu.interfaces.dto;

import jakarta.validation.constraints.Size;
import org.apache.commons.lang3.StringUtils;

public record AddressRequest(
        @Size(max = 20) String provinceCode,
        @Size(max = 20) String cityCode,
        @Size(max = 20) String districtCode,
        @Size(max = 20) String streetCode,
        @Size(max = 255) String detailAddr
) {
    public boolean isAddressAllEmpty() {
        return StringUtils.isAllBlank(provinceCode, cityCode, districtCode, streetCode, detailAddr);
    }

    public boolean isAddressNoneEmpty() {
        return StringUtils.isNoneBlank(provinceCode, cityCode, districtCode, streetCode, detailAddr);
    }

    public void validateRegionCodes() {
        if (isAddressAllEmpty() || isAddressNoneEmpty()) {
            return;
        }

        throw new IllegalArgumentException(
                "provinceCode, cityCode, districtCode and streetCode must all be provided or all be empty");

    }


}
