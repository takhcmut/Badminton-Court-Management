package com.badmintonclub.common.response.location;

import java.util.List;

public record AdministrativeDivisionDistrictResponse(
    String code,
    String name,
    List<AdministrativeDivisionWardResponse> wards
) {
    public AdministrativeDivisionDistrictResponse normalize() {
        List<AdministrativeDivisionWardResponse> normalizedWards = wards == null
            ? List.of()
            : wards.stream()
                .map(AdministrativeDivisionWardResponse::normalize)
                .filter(ward -> !ward.code().isBlank() && !ward.name().isBlank())
                .toList();

        return new AdministrativeDivisionDistrictResponse(
            code == null ? "" : String.valueOf(code).trim(),
            name == null ? "" : name.trim(),
            normalizedWards
        );
    }
}
