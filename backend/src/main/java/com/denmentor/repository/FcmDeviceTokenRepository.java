package com.denmentor.repository;

import com.denmentor.entity.FcmDeviceToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FcmDeviceTokenRepository extends JpaRepository<FcmDeviceToken, UUID> {
    List<FcmDeviceToken> findAllByUser_Id(UUID userId);
    Optional<FcmDeviceToken> findByDeviceToken(String deviceToken);
}

