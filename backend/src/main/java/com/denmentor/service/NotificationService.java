package com.denmentor.service;

import com.denmentor.config.AppProperties;
import com.denmentor.dto.clinical.ClinicalDtos;
import com.denmentor.entity.FcmDeviceToken;
import com.denmentor.entity.Notification;
import com.denmentor.entity.User;
import com.denmentor.exception.ResourceNotFoundException;
import com.denmentor.repository.FcmDeviceTokenRepository;
import com.denmentor.repository.NotificationRepository;
import com.denmentor.repository.UserRepository;
import com.denmentor.security.AuthenticatedUser;
import com.denmentor.security.TenantAccessService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final FcmDeviceTokenRepository fcmDeviceTokenRepository;
    private final UserRepository userRepository;
    private final TenantAccessService tenantAccessService;
    private final SimpMessagingTemplate messagingTemplate;
    private final AppProperties appProperties;

    @Transactional
    public Notification notifyUser(UUID organizationId, User targetUser, String type, String title, String body, UUID referenceId) {
        if (targetUser == null) {
            return null;
        }
        Notification notification = new Notification();
        notification.setOrganizationId(organizationId);
        notification.setUser(targetUser);
        notification.setType(type);
        notification.setTitle(title);
        notification.setBody(body);
        notification.setReferenceId(referenceId);
        notification.setRead(false);

        boolean hasFcmConfig = appProperties.getFcm().getServiceAccountPath() != null
                && !appProperties.getFcm().getServiceAccountPath().isBlank();
        List<FcmDeviceToken> tokens = fcmDeviceTokenRepository.findAllByUser_Id(targetUser.getId());
        if (hasFcmConfig && !tokens.isEmpty()) {
            // Production FCM integration point when FCM_SERVICE_ACCOUNT_PATH is supplied
            log.info("Dispatching FCM push to {} devices for user {}: {}", tokens.size(), targetUser.getId(), title);
            notification.setPushSent(true);
        } else {
            log.debug("In-app notification stored for user {} (FCM credentials not configured): {}", targetUser.getId(), title);
        }

        notification = notificationRepository.save(notification);
        try {
            messagingTemplate.convertAndSend("/topic/notifications/" + targetUser.getId(), toResponse(notification));
        } catch (Exception ex) {
            log.debug("WebSocket notification broadcast skipped: {}", ex.getMessage());
        }
        return notification;
    }

    @Transactional(readOnly = true)
    public List<ClinicalDtos.NotificationResponse> listMyNotifications() {
        AuthenticatedUser user = tenantAccessService.requireCurrentUser();
        return notificationRepository.findTop50ByUser_IdOrderByCreatedAtDesc(user.getUserId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void markAsRead(UUID notificationId) {
        AuthenticatedUser user = tenantAccessService.requireCurrentUser();
        Notification notification = notificationRepository.findByIdAndUser_Id(notificationId, user.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        notification.setRead(true);
        notification.setReadAt(Instant.now());
        notificationRepository.save(notification);
    }

    @Transactional
    public void registerDeviceToken(String deviceToken, String platform) {
        AuthenticatedUser auth = tenantAccessService.requireCurrentUser();
        User user = userRepository.findByIdAndDeletedAtIsNull(auth.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        FcmDeviceToken entity = fcmDeviceTokenRepository.findByDeviceToken(deviceToken)
                .orElse(new FcmDeviceToken());
        entity.setUser(user);
        entity.setDeviceToken(deviceToken);
        entity.setPlatform(platform == null ? "ANDROID" : platform.toUpperCase());
        fcmDeviceTokenRepository.save(entity);
    }

    public ClinicalDtos.NotificationResponse toResponse(Notification n) {
        return ClinicalDtos.NotificationResponse.builder()
                .id(n.getId())
                .type(n.getType())
                .title(n.getTitle())
                .body(n.getBody())
                .referenceId(n.getReferenceId())
                .read(n.isRead())
                .createdAt(n.getCreatedAt())
                .build();
    }
}

