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
        join u.globalRoles gr
        where gr = :role
          and u.deletedAt is null
          and u.status = :status
        order by u.fullName, u.email
    """)
    List<UserEntity> findActiveUsersByGlobalRole(
            @Param("role") GlobalRole role,
            @Param("status") UserStatus status
    );

    @Query(value = """
        select distinct u.*
        from app.auth_users u
        join app.auth_user_global_roles gr on u.id = gr.user_id
        where gr.role = cast(:#{#role.name()} as app.global_role)
          and u.deleted_at is null
          and u.status = cast(:#{#status.name()} as app.user_status)
          and (
                lower(coalesce(u.full_name, '')) like '%' || lower(cast(:keyword as text)) || '%'
                or lower(u.email) like '%' || lower(cast(:keyword as text)) || '%'
                or lower(coalesce(u.phone, '')) like '%' || lower(cast(:keyword as text)) || '%'
          )
        order by u.full_name, u.email
    """, nativeQuery = true)
    List<UserEntity> searchUsersByGlobalRole(
            @Param("role") GlobalRole role,
            @Param("status") UserStatus status,
            @Param("keyword") String keyword
    );

    @Query("""
        select u
        from UserEntity u
        where u.deletedAt is null
          and u.status = :status
        order by u.fullName asc, u.email asc
    """)
    List<UserEntity> findActiveUsers(
            @Param("status") UserStatus status
    );

    @Query(value = """
        select u.*
        from app.auth_users u
        where u.deleted_at is null
          and u.status = cast(:#{#status.name()} as app.user_status)
          and (
                lower(coalesce(u.full_name, '')) like '%' || lower(cast(:keyword as text)) || '%'
                or lower(u.email) like '%' || lower(cast(:keyword as text)) || '%'
                or lower(coalesce(u.phone, '')) like '%' || lower(cast(:keyword as text)) || '%'
          )
        order by u.full_name asc, u.email asc
    """, nativeQuery = true)
    List<UserEntity> searchActiveUsers(
            @Param("status") UserStatus status,
            @Param("keyword") String keyword
    );
}