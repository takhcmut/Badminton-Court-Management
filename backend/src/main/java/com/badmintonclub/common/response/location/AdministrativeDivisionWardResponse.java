package com.badmintonclub.common.response.location;

public record AdministrativeDivisionWardResponse(
    String code,
    String name
) {
    public AdministrativeDivisionWardResponse normalize() {
        return new AdministrativeDivisionWardResponse(
            code == null ? "" : String.valueOf(code).trim(),
            name == null ? "" : name.trim()
        );
    }
}
