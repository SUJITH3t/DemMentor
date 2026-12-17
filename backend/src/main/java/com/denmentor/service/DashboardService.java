package com.denmentor.service;

import com.denmentor.dto.appointment.AppointmentDtos;
import com.denmentor.entity.Appointment;
import com.denmentor.entity.Patient;
import com.denmentor.repository.AppointmentRepository;
import com.denmentor.repository.AuditLogRepository;
import com.denmentor.repository.BranchRepository;
import com.denmentor.repository.FollowUpRepository;
import com.denmentor.repository.PatientRepository;
import com.denmentor.security.AuthenticatedUser;
import com.denmentor.security.TenantAccessService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final TenantAccessService tenantAccessService;
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final FollowUpRepository followUpRepository;
    private final BranchRepository branchRepository;
    private final AuditLogRepository auditLogRepository;
    private final AppointmentService appointmentService;

    @Transactional(readOnly = true)
    public AppointmentDtos.DashboardSummaryResponse getSummary(UUID branchId) {
        AuthenticatedUser auth = tenantAccessService.requireClinicMember();
        UUID orgId = auth.getOrganizationId();
        if (branchId != null) {
            tenantAccessService.requireBranchAccess(branchId);
        }

        LocalDate today = LocalDate.now();
        long todaysCount = branchId != null
                ? appointmentRepository.countByOrganizationIdAndBranch_IdAndAppointmentDateAndDeletedAtIsNull(orgId, branchId, today)
                : appointmentRepository.countByOrganizationIdAndAppointmentDateAndDeletedAtIsNull(orgId, today);

        long totalPatients = branchId != null
                ? patientRepository.countByOrganization_IdAndPrimaryBranch_IdAndDeletedAtIsNull(orgId, branchId)
                : patientRepository.countByOrganization_IdAndDeletedAtIsNull(orgId);

        long pendingCount = branchId != null
                ? appointmentRepository.countByOrganizationIdAndBranch_IdAndStatusAndDeletedAtIsNull(orgId, branchId, "PENDING")
                : appointmentRepository.countByOrganizationIdAndStatusAndDeletedAtIsNull(orgId, "PENDING");

        long completedCount = branchId != null
                ? appointmentRepository.countByOrganizationIdAndBranch_IdAndStatusAndDeletedAtIsNull(orgId, branchId, "COMPLETED")
                : appointmentRepository.countByOrganizationIdAndStatusAndDeletedAtIsNull(orgId, "COMPLETED");

        long upcomingFollowUps = branchId != null
                ? followUpRepository.countByOrganizationIdAndBranch_IdAndStatusAndDeletedAtIsNull(orgId, branchId, "UPCOMING")
                : followUpRepository.countByOrganizationIdAndStatusAndDeletedAtIsNull(orgId, "UPCOMING");

        long activeBranches = branchRepository.countByOrganization_IdAndDeletedAtIsNullAndActiveTrue(orgId);

        List<Appointment> allOrgAppts = appointmentRepository.findAllActiveByOrg(orgId);
        List<Appointment> branchFiltered = branchId == null
                ? allOrgAppts
                : allOrgAppts.stream().filter(a -> a.getBranch().getId().equals(branchId)).toList();

        List<Appointment> todaysList = branchFiltered.stream()
                .filter(a -> today.equals(a.getAppointmentDate()))
                .toList();
        List<Appointment> upcomingList = branchFiltered.stream()
                .filter(a -> !a.getAppointmentDate().isBefore(today)
                        && ("PENDING".equals(a.getStatus()) || "CONFIRMED".equals(a.getStatus())))
                .limit(10)
                .toList();

        List<Patient> recentPatients = branchId != null
                ? patientRepository.findTop5ByOrganization_IdAndPrimaryBranch_IdAndDeletedAtIsNullOrderByCreatedAtDesc(orgId, branchId)
                : patientRepository.findTop5ByOrganization_IdAndDeletedAtIsNullOrderByCreatedAtDesc(orgId);

        List<AppointmentDtos.RecentActivityItem> activities = auditLogRepository
                .findAllByOrganizationIdOrderByCreatedAtDesc(orgId, PageRequest.of(0, 8))
                .getContent().stream()
                .map(a -> AppointmentDtos.RecentActivityItem.builder()
                        .id(a.getId())
                        .action(a.getAction())
                        .resourceType(a.getResourceType())
                        .details(a.getDetails())
                        .createdAt(a.getCreatedAt())
                        .build())
                .toList();

        return AppointmentDtos.DashboardSummaryResponse.builder()
                .todaysAppointmentsCount(todaysCount)
                .totalPatientsCount(totalPatients)
                .pendingAppointmentsCount(pendingCount)
                .completedAppointmentsCount(completedCount)
                .upcomingFollowUpsCount(upcomingFollowUps)
                .activeBranchesCount(activeBranches)
                .todaysAppointments(todaysList.stream().map(appointmentService::toResponse).toList())
                .upcomingAppointments(upcomingList.stream().map(appointmentService::toResponse).toList())
                .recentPatients(recentPatients.stream()
                        .map(p -> AppointmentDtos.RecentPatientItem.builder()
                                .id(p.getId())
                                .patientCode(p.getPatientCode())
                                .fullName(p.getFullName())
                                .phone(p.getPhone())
                                .branchName(p.getPrimaryBranch() != null ? p.getPrimaryBranch().getName() : null)
                                .createdAt(p.getCreatedAt())
                                .build())
                        .toList())
                .recentActivities(activities)
                .build();
    }
}

