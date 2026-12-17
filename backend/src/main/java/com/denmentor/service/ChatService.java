package com.denmentor.service;

import com.denmentor.dto.clinical.ClinicalDtos;
import com.denmentor.entity.ChatConversation;
import com.denmentor.entity.ChatMessage;
import com.denmentor.entity.Organization;
import com.denmentor.entity.Patient;
import com.denmentor.entity.SubscriptionPlan;
import com.denmentor.entity.User;
import com.denmentor.exception.ApiException;
import com.denmentor.exception.ForbiddenException;
import com.denmentor.exception.ResourceNotFoundException;
import com.denmentor.repository.ChatConversationRepository;
import com.denmentor.repository.ChatMessageRepository;
import com.denmentor.repository.OrganizationRepository;
import com.denmentor.repository.PatientRepository;
import com.denmentor.repository.UserRepository;
import com.denmentor.security.AuthenticatedUser;
import com.denmentor.security.TenantAccessService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final TenantAccessService tenantAccessService;
    private final ChatConversationRepository conversationRepository;
    private final ChatMessageRepository messageRepository;
    private final OrganizationRepository organizationRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final PrivateFileStorageService storageService;
    private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional
    public ClinicalDtos.ChatConversationResponse startOrGetConversationForDoctor(UUID patientId) {
        AuthenticatedUser auth = tenantAccessService.requireDoctorOwner();
        UUID orgId = auth.getOrganizationId();
        tenantAccessService.requireActivePlanFeature(orgId,
                SubscriptionPlan::isDoctorPatientChatEnabled, "Doctor-Patient Chat");

        Patient patient = patientRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(patientId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        User doctor = userRepository.findByIdAndDeletedAtIsNull(auth.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        ChatConversation conv = conversationRepository
                .findByOrganizationIdAndPatient_IdAndDoctorUser_Id(orgId, patient.getId(), doctor.getId())
                .orElseGet(() -> {
                    ChatConversation c = new ChatConversation();
                    c.setOrganizationId(orgId);
                    c.setBranch(patient.getPrimaryBranch());
                    c.setPatient(patient);
                    c.setDoctorUser(doctor);
                    return conversationRepository.save(c);
                });
        return toConversationResponse(conv);
    }

    @Transactional(readOnly = true)
    public List<ClinicalDtos.ChatConversationResponse> listConversations() {
        AuthenticatedUser auth = tenantAccessService.requireCurrentUser();
        if (auth.isPatient()) {
            return conversationRepository.findAllByPatient_User_IdOrderByLastMessageAtDescCreatedAtDesc(auth.getUserId())
                    .stream().map(this::toConversationResponse).toList();
        }
        UUID orgId = tenantAccessService.requireOrganizationId();
        return conversationRepository.findAllByOrganizationIdOrderByLastMessageAtDescCreatedAtDesc(orgId)
                .stream().map(this::toConversationResponse).toList();
    }

    @Transactional
    public List<ClinicalDtos.ChatMessageResponse> listMessages(UUID conversationId) {
        AuthenticatedUser auth = tenantAccessService.requireCurrentUser();
        ChatConversation conv = loadAuthorizedConversation(conversationId, auth);

        List<ChatMessage> messages = messageRepository.findAllByConversation_IdOrderByCreatedAtAsc(conv.getId());
        Instant now = Instant.now();
        boolean changed = false;
        for (ChatMessage m : messages) {
            if (!m.isRead() && !m.getSenderUser().getId().equals(auth.getUserId())) {
                m.setRead(true);
                m.setReadAt(now);
                changed = true;
            }
        }
        if (changed) {
            messageRepository.saveAll(messages);
        }
        return messages.stream().map(this::toMessageResponse).toList();
    }

    @Transactional
    public ClinicalDtos.ChatMessageResponse sendTextMessage(UUID conversationId, String content, AuthenticatedUser auth) {
        if (content == null || content.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Message content cannot be empty");
        }
        ChatConversation conv = loadAuthorizedConversation(conversationId, auth);
        tenantAccessService.requireActivePlanFeature(conv.getOrganizationId(),
                SubscriptionPlan::isDoctorPatientChatEnabled, "Doctor-Patient Chat");

        User sender = userRepository.findByIdAndDeletedAtIsNull(auth.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Sender user not found"));

        ChatMessage msg = new ChatMessage();
        msg.setOrganizationId(conv.getOrganizationId());
        msg.setConversation(conv);
        msg.setSenderUser(sender);
        msg.setSenderRole(auth.isPatient() ? "PATIENT" : "DOCTOR");
        msg.setMessageType("TEXT");
        msg.setContent(content.trim());
        msg.setRead(false);
        msg = messageRepository.save(msg);

        String preview = content.trim();
        if (preview.length() > 140) {
            preview = preview.substring(0, 140) + "...";
        }
        conv.setLastMessageAt(Instant.now());
        conv.setLastMessagePreview(preview);
        conversationRepository.save(conv);

        ClinicalDtos.ChatMessageResponse dto = toMessageResponse(msg);
        broadcastAndNotify(conv, sender, auth, dto);
        return dto;
    }

    @Transactional
    public ClinicalDtos.ChatMessageResponse sendImageMessage(UUID conversationId, MultipartFile image, String caption) {
        AuthenticatedUser auth = tenantAccessService.requireCurrentUser();
        ChatConversation conv = loadAuthorizedConversation(conversationId, auth);
        tenantAccessService.requireActivePlanFeature(conv.getOrganizationId(),
                SubscriptionPlan::isDoctorPatientChatEnabled, "Doctor-Patient Chat");

        User sender = userRepository.findByIdAndDeletedAtIsNull(auth.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Sender not found"));
        PrivateFileStorageService.StoredFile stored = storageService.store(
                conv.getOrganizationId(), conv.getPatient().getId(), image);

        ChatMessage msg = new ChatMessage();
        msg.setOrganizationId(conv.getOrganizationId());
        msg.setConversation(conv);
        msg.setSenderUser(sender);
        msg.setSenderRole(auth.isPatient() ? "PATIENT" : "DOCTOR");
        msg.setMessageType("IMAGE");
        msg.setContent(caption != null && !caption.isBlank() ? caption.trim() : "Shared an image");
        msg.setAttachmentStorageKey(stored.storageKey());
        msg.setAttachmentContentType(stored.contentType());
        msg.setRead(false);
        msg = messageRepository.save(msg);

        conv.setLastMessageAt(Instant.now());
        conv.setLastMessagePreview("[Image] " + msg.getContent());
        conversationRepository.save(conv);

        ClinicalDtos.ChatMessageResponse dto = toMessageResponse(msg);
        broadcastAndNotify(conv, sender, auth, dto);
        return dto;
    }

    @Transactional(readOnly = true)
    public DocumentService.FilePayload loadAttachment(UUID messageId) {
        AuthenticatedUser auth = tenantAccessService.requireCurrentUser();
        ChatMessage msg = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Chat message not found"));
        loadAuthorizedConversation(msg.getConversation().getId(), auth);
        if (msg.getAttachmentStorageKey() == null) {
            throw new ResourceNotFoundException("No attachment on this message");
        }
        return new DocumentService.FilePayload(
                storageService.load(msg.getAttachmentStorageKey()),
                msg.getAttachmentContentType(),
                "attachment");
    }

    private void broadcastAndNotify(ChatConversation conv, User sender, AuthenticatedUser auth, ClinicalDtos.ChatMessageResponse dto) {
        try {
            messagingTemplate.convertAndSend("/topic/chat/" + conv.getId(), dto);
        } catch (Exception ex) {
            log.debug("WebSocket broadcast skipped: {}", ex.getMessage());
        }

        User recipient = auth.isPatient() ? conv.getDoctorUser() : conv.getPatient().getUser();
        if (recipient != null) {
            notificationService.notifyUser(conv.getOrganizationId(), recipient, "NEW_CHAT_MESSAGE",
                    "New message from " + sender.getFullName(),
                    dto.getContent(), conv.getId());
        }
    }

    public ChatConversation loadAuthorizedConversation(UUID conversationId, AuthenticatedUser auth) {
        ChatConversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));

        if (auth.isPatient()) {
            User patUser = conv.getPatient().getUser();
            if (patUser == null || !patUser.getId().equals(auth.getUserId())) {
                throw new ForbiddenException("You are not authorized to access this conversation");
            }
            return conv;
        }
        if (auth.getOrganizationId() == null || !conv.getOrganizationId().equals(auth.getOrganizationId())) {
            throw new ForbiddenException("Cross-organization chat access denied");
        }
        return conv;
    }

    public ClinicalDtos.ChatConversationResponse toConversationResponse(ChatConversation c) {
        String orgName = organizationRepository.findByIdAndDeletedAtIsNull(c.getOrganizationId())
                .map(Organization::getName).orElse("Dental Clinic");
        return ClinicalDtos.ChatConversationResponse.builder()
                .id(c.getId())
                .organizationId(c.getOrganizationId())
                .organizationName(orgName)
                .branchId(c.getBranch() != null ? c.getBranch().getId() : null)
                .patientId(c.getPatient().getId())
                .patientName(c.getPatient().getFullName())
                .doctorUserId(c.getDoctorUser().getId())
                .doctorName(c.getDoctorUser().getFullName())
                .lastMessageAt(c.getLastMessageAt())
                .lastMessagePreview(c.getLastMessagePreview())
                .build();
    }

    public ClinicalDtos.ChatMessageResponse toMessageResponse(ChatMessage m) {
        return ClinicalDtos.ChatMessageResponse.builder()
                .id(m.getId())
                .conversationId(m.getConversation().getId())
                .senderUserId(m.getSenderUser().getId())
                .senderName(m.getSenderUser().getFullName())
                .senderRole(m.getSenderRole())
                .messageType(m.getMessageType())
                .content(m.getContent())
                .hasAttachment(m.getAttachmentStorageKey() != null)
                .attachmentContentType(m.getAttachmentContentType())
                .read(m.isRead())
                .readAt(m.getReadAt())
                .createdAt(m.getCreatedAt())
                .build();
    }
}

