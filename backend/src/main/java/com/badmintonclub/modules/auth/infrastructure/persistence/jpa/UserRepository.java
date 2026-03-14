package com.badmintonclub.modules.auth.infrastructure.persistence.jpa;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;

public interface  UserRepository extends JpaRepository<UserEntity, UUID> {
}
