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
        String status = court.getStatus() != null ? court.getStatus().toString() : "ACTIVE";

        String sql = """
            INSERT INTO app.courts (
                owner_user_id,
                name, address_line, ward, district, city,
                latitude, longitude,
                hourly_rate,
                amenities,
                is_public,
                status,
                deleted_at
            )
            VALUES (
                :ownerUserId,
                :name, :addressLine, :ward, :district, :city,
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
            .setParameter("district", court.getDistrict())
            .setParameter("city", court.getCity())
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
        String status = court.getStatus() != null ? court.getStatus().toString() : "ACTIVE";

        String sql = """
            UPDATE app.courts
            SET
                name         = :name,
                address_line = :addressLine,
                ward         = :ward,
                district     = :district,
                city         = :city,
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
            .setParameter("district", court.getDistrict())
            .setParameter("city", court.getCity())
            .setParameter("latitude", court.getLatitude())
            .setParameter("longitude", court.getLongitude())
            .setParameter("hourlyRate", court.getHourlyRate())
            .setParameter("amenities", amenitiesJson)
            .setParameter("isPublic", isPublic)
            .setParameter("status", status)
            .executeUpdate();
    }

    @Override
    public void replaceCourtPhotos(UUID courtId, List<String> photoUrls) {
        // TODO: Implement photo replacement logic
    }
}