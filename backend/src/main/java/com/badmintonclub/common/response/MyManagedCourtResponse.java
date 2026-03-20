package com.badmintonclub.common.response;

import java.util.UUID;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MyManagedCourtResponse {
    private UUID courtId;
    private String courtName;
    private String addressLine;
    private String ward;
    private String district;
    private String city;
    private String role; // OWNER | STAFF
}