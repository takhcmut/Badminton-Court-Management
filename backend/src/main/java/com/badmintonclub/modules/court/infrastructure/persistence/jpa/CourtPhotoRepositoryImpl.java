package com.badmintonclub.modules.court.infrastructure.persistence.jpa;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import com.badmintonclub.modules.court.infrastructure.persistence.jpa.helper.PhotoUrlSanitizer;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
public class CourtPhotoRepositoryImpl implements CourtPhotoRepositoryCustom {

    @PersistenceContext
    private EntityManager em;
    private final PhotoUrlSanitizer sanitizer;

    public CourtPhotoRepositoryImpl(PhotoUrlSanitizer sanitizer) {
        this.sanitizer = sanitizer;
    }

    @Override
    public void replace(UUID courtId, List<String> photoUrls) {
        List<String> clean = sanitizer.sanitize(photoUrls);

        em.createNativeQuery("DELETE FROM app.court_photos WHERE court_id = :courtId")
            .setParameter("courtId", courtId)
            .executeUpdate();

        if (clean.isEmpty()) return;

        String insertSql = """
            INSERT INTO app.court_photos (court_id, url, sort_order)
            VALUES (:courtId, :url, :sortOrder)
            """;

        for (int i = 0; i < clean.size(); i++) {
            em.createNativeQuery(insertSql)
                .setParameter("courtId", courtId)
                .setParameter("url", clean.get(i))
                .setParameter("sortOrder", i)
                .executeUpdate();
        }
    }
}