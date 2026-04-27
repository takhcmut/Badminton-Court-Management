package com.badmintonclub.modules.court.infrastructure.persistence.jpa;

import java.util.UUID;
import java.util.List;

import org.springframework.stereotype.Repository;

import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.helper.AmenitiesJsonSerializer;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.helper.JacksonAmenitiesJsonSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
public class CourtRepositoryImpl implements CourtRepositoryCustom {

    private static final String DEFAULT_INSERT_STATUS = "INACTIVE";

    @PersistenceContext
    private EntityManager entityManager;

    private final AmenitiesJsonSerializer amenitiesSerializer;

    public CourtRepositoryImpl(ObjectMapper objectMapper) {
        this.amenitiesSerializer = new JacksonAmenitiesJsonSerializer(objectMapper);
    }

    @Override
    public UUID insertCourt(Court court) {
        String amenitiesJson = amenitiesSerializer.toJson(court.getAmenities());
        boolean isPublic = court.getIsPublic() != null ? court.getIsPublic() : true;
        
        String status = DEFAULT_INSERT_STATUS;

        String sql = """
            INSERT INTO app.courts (
                owner_user_id,
                name, address_line, ward, ward_code, district, district_code, city, province_code,
                latitude, longitude,
                hourly_rate,
                amenities,
                is_public,
                status,
                deleted_at
            )
            VALUES (
                :ownerUserId,
                :name, :addressLine, :ward, :wardCode, :district, :districtCode, :city, :provinceCode,
                :latitude, :longitude,
                :hourlyRate,
                CAST(:amenities AS jsonb),
                :isPublic,
                CAST(:status AS app.court_status),
                NULL
            )
            RETURNING id
            """;

        Object result = entityManager.createNativeQuery(sql)
            .setParameter("ownerUserId", court.getOwnerUserId())
            .setParameter("name", court.getName())
            .setParameter("addressLine", court.getAddressLine())
            .setParameter("ward", court.getWard())
            .setParameter("wardCode", court.getWardCode())
            .setParameter("district", court.getDistrict())
            .setParameter("districtCode", court.getDistrictCode())
            .setParameter("city", court.getCity())
            .setParameter("provinceCode", court.getProvinceCode())
            .setParameter("latitude", court.getLatitude())
            .setParameter("longitude", court.getLongitude())
            .setParameter("hourlyRate", court.getHourlyRate())
            .setParameter("amenities", amenitiesJson)
            .setParameter("isPublic", isPublic)
            .setParameter("status", status)
            .getSingleResult();

        return (result instanceof UUID u) ? u : UUID.fromString(String.valueOf(result));
    }

    @Override
    public int updateCourt(Court court) {
        if (court.getId() == null) {
            throw new IllegalArgumentException("court.id is required for update");
        }

        String amenitiesJson = amenitiesSerializer.toJson(court.getAmenities());
        boolean isPublic = court.getIsPublic() != null ? court.getIsPublic() : true;

        String status = court.getStatus() != null ? court.getStatus().name() : Court.CourtStatus.ACTIVE.name();

        String sql = """
            UPDATE app.courts
            SET
                name         = :name,
                address_line = :addressLine,
                ward         = :ward,
                ward_code    = :wardCode,
                district     = :district,
                district_code = :districtCode,
                city         = :city,
                province_code = :provinceCode,
                latitude     = :latitude,
                longitude    = :longitude,
                hourly_rate  = :hourlyRate,
                amenities    = CAST(:amenities AS jsonb),
                is_public    = :isPublic,
                status       = CAST(:status AS app.court_status),
                deleted_at   = NULL
            WHERE id = :id
            """;

        return entityManager.createNativeQuery(sql)
            .setParameter("id", court.getId())
            .setParameter("name", court.getName())
            .setParameter("addressLine", court.getAddressLine())
            .setParameter("ward", court.getWard())
            .setParameter("wardCode", court.getWardCode())
            .setParameter("district", court.getDistrict())
            .setParameter("districtCode", court.getDistrictCode())
            .setParameter("city", court.getCity())
            .setParameter("provinceCode", court.getProvinceCode())
            .setParameter("latitude", court.getLatitude())
            .setParameter("longitude", court.getLongitude())
            .setParameter("hourlyRate", court.getHourlyRate())
            .setParameter("amenities", amenitiesJson)
            .setParameter("isPublic", isPublic)
            .setParameter("status", status)
            .executeUpdate();
    }
}
