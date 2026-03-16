package com.badmintonclub.modules.auth.infrastructure.persistence.jpa;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;

public interface UserRepository extends JpaRepository<UserEntity, UUID> {

    Optional<UserEntity> findByEmail(String email);

    boolean existsByEmail(String email);

    @Query("""
        select distinct u
        from UserEntity u
        left join fetch u.globalRoles
        where u.id = :id
    """)
    Optional<UserEntity> findByIdWithRoles(@Param("id") UUID id);

    @Query("""
        select distinct u
        from UserEntity u
        left join fetch u.globalRoles
        where lower(u.email) = lower(:email)
    """)
    Optional<UserEntity> findByEmailWithRoles(@Param("email") String email);
}