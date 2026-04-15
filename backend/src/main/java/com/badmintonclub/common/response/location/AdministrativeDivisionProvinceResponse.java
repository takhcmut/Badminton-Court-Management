package com.badmintonclub.common.response.location;

import java.util.List;

public record AdministrativeDivisionProvinceResponse(
    String code,
    String name,
    List<AdministrativeDivisionDistrictResponse> districts
) {
    public AdministrativeDivisionProvinceResponse normalize() {
        List<AdministrativeDivisionDistrictResponse> normalizedDistricts = districts == null
            ? List.of()
            : districts.stream()
                .map(AdministrativeDivisionDistrictResponse::normalize)
                .filter(district -> !district.code().isBlank() && !district.name().isBlank())
                .toList();

        return new AdministrativeDivisionProvinceResponse(
            code == null ? "" : String.valueOf(code).trim(),
            name == null ? "" : name.trim(),
            normalizedDistricts
        );
    }
}
