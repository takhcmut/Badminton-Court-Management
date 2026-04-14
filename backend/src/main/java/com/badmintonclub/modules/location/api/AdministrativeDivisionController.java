package com.badmintonclub.modules.location.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.location.AdministrativeDivisionProvinceResponse;
import com.badmintonclub.modules.location.application.AdministrativeDivisionService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/administrative-divisions")
@RequiredArgsConstructor
public class AdministrativeDivisionController {

    private final AdministrativeDivisionService administrativeDivisionService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<AdministrativeDivisionProvinceResponse>>> getAdministrativeDivisions() {
        List<AdministrativeDivisionProvinceResponse> details =
            administrativeDivisionService.getAdministrativeDivisions();

        ApiResponse<List<AdministrativeDivisionProvinceResponse>> response =
            ApiResponse.<List<AdministrativeDivisionProvinceResponse>>builder()
                .code("ADMINISTRATIVE_DIVISIONS_FETCHED")
                .status(HttpStatus.OK)
                .details(details)
                .build();

        return ResponseEntity.ok(response);
    }
}
