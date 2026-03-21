package com.badmintonclub.modules.staff.infrastructure.persistence.projection;

import java.util.UUID;

public interface MyManagedCourtProjection {
    UUID getCourtId();
    String getCourtName();
    String getAddressLine();
    String getWard();
    String getDistrict();
    String getCity();
}