package com.denmentor.repository;

import com.denmentor.entity.ChatConversation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChatConversationRepository extends JpaRepository<ChatConversation, UUID> {
    List<ChatConversation> findAllByOrganizationIdOrderByLastMessageAtDescCreatedAtDesc(UUID organizationId);
    List<ChatConversation> findAllByPatient_User_IdOrderByLastMessageAtDescCreatedAtDesc(UUID patientUserId);
    Optional<ChatConversation> findByOrganizationIdAndPatient_IdAndDoctorUser_Id(UUID organizationId, UUID patientId, UUID doctorUserId);
    Optional<ChatConversation> findByIdAndOrganizationId(UUID id, UUID organizationId);
}

