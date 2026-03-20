package com.badmintonclub.modules.auth.infrastructure.persistence.jpa;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.badmintonclub.modules.auth.domain.model.GlobalRole;
import com.badmintonclub.modules.auth.domain.model.UserStatus;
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

    @Query("""
        select distinct u
        from UserEntity u
        join u.globalRoles r
        where r = :role
          and u.deletedAt is null
          and u.status = :status
          and (
                :keyword is null
                or trim(:keyword) = ''
                or lower(u.fullName) like lower(concat('%', :keyword, '%'))
                or lower(u.email) like lower(concat('%', :keyword, '%'))
                or lower(coalesce(u.phone, '')) like lower(concat('%', :keyword, '%'))
          )
        order by u.fullName asc, u.email asc
    """)
    List<UserEntity> searchUsersByGlobalRole(
            @Param("role") GlobalRole role,
            @Param("status") UserStatus status,
            @Param("keyword") String keyword
    );
}