package com.denmentor.service;

import com.denmentor.dto.appointment.AppointmentDtos;
import com.denmentor.entity.Appointment;
import com.denmentor.entity.AppointmentStatusHistory;
import com.denmentor.entity.Branch;
import com.denmentor.entity.DentalService;
import com.denmentor.entity.Organization;
import com.denmentor.entity.Patient;
import com.denmentor.entity.User;
import com.denmentor.exception.ApiException;
import com.denmentor.exception.ConflictException;
import com.denmentor.exception.ResourceNotFoundException;
import com.denmentor.repository.AppointmentRepository;
import com.denmentor.repository.AppointmentStatusHistoryRepository;
import com.denmentor.repository.BranchRepository;
import com.denmentor.repository.DentalServiceRepository;
import com.denmentor.repository.OrganizationRepository;
import com.denmentor.repository.PatientRepository;
import com.denmentor.repository.UserRepository;
import com.denmentor.security.AuthenticatedUser;
import com.denmentor.security.TenantAccessService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private static final Set<String> VALID_STATUSES = Set.of("PENDING", "CONFIRMED", "COMPLETED", "CANCELLED", "NO_SHOW");

    private final TenantAccessService tenantAccessService;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentStatusHistoryRepository statusHistoryRepository;
    private final BranchRepository branchRepository;
    private final PatientRepository patientRepository;
    private final OrganizationRepository organizationRepository;
    private final DentalServiceRepository dentalServiceRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public List<AppointmentDtos.AppointmentResponse> listAppointments(UUID branchId, LocalDate date, String status) {
        AuthenticatedUser auth = tenantAccessService.requireClinicMember();
        UUID orgId = auth.getOrganizationId();
        if (branchId != null) {
            tenantAccessService.requireBranchAccess(branchId);
        }
        String normalizedStatus = (status == null || status.isBlank()) ? null : status.trim().toUpperCase();
        List<Appointment> list = appointmentRepository.findAllActiveByOrg(orgId).stream()
                .filter(a -> branchId == null || a.getBranch().getId().equals(branchId))
                .filter(a -> date == null || date.equals(a.getAppointmentDate()))
                .filter(a -> normalizedStatus == null || normalizedStatus.equals(a.getStatus()))
                .toList();

        if (auth.isBranchStaff() && branchId == null) {
            Set<UUID> allowed = auth.getBranchPermissions().keySet();
            list = list.stream().filter(a -> allowed.contains(a.getBranch().getId())).toList();
        }
        return list.stream().map(this::toResponse).toList();
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse createAppointment(AppointmentDtos.CreateAppointmentRequest req) {
        AuthenticatedUser auth = tenantAccessService.requireClinicMember();
        Organization org = tenantAccessService.requireCurrentOrganization();
        tenantAccessService.requireActiveSubscription(org.getId());
        tenantAccessService.requireBranchPermission(req.getBranchId(), "APPOINTMENT_MANAGE");

        Branch branch = branchRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(req.getBranchId(), org.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
        Patient patient = patientRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(req.getPatientId(), org.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        User actor = userRepository.findByIdAndDeletedAtIsNull(auth.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Actor user not found"));

        User doctor = req.getDoctorUserId() != null
                ? userRepository.findByIdAndDeletedAtIsNull(req.getDoctorUserId())
                        .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"))
                : org.getOwnerUser();

        DentalService service = null;
        int durationMins = 30;
        String serviceName = req.getServiceName();
        if (req.getDentalServiceId() != null) {
            service = dentalServiceRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(req.getDentalServiceId(), org.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Dental service not found"));
            durationMins = service.getDurationMinutes();
            if (serviceName == null || serviceName.isBlank()) {
                serviceName = service.getName();
            }
        }

        LocalTime startTime = req.getStartTime();
        LocalTime endTime = req.getEndTime() != null ? req.getEndTime() : startTime.plusMinutes(durationMins);
        if (!endTime.isAfter(startTime)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Appointment end time must be after start time");
        }

        validateNoDoubleBooking(org.getId(), doctor.getId(), req.getAppointmentDate(), startTime, endTime, null);

        Appointment appt = new Appointment();
        appt.setOrganizationId(org.getId());
        appt.setBranch(branch);
        appt.setPatient(patient);
        appt.setDoctorUser(doctor);
        appt.setDentalService(service);
        appt.setServiceNameSnapshot(serviceName);
        appt.setAppointmentDate(req.getAppointmentDate());
        appt.setStartTime(startTime);
        appt.setEndTime(endTime);
        appt.setStatus("PENDING");
        appt.setNotes(req.getNotes());
        appt.setBookedByUser(actor);
        appt = appointmentRepository.save(appt);

        recordStatusHistory(org.getId(), appt, null, "PENDING", actor, "Appointment scheduled");
        auditLogService.log(org.getId(), branch.getId(), "APPOINTMENT_CREATED", "APPOINTMENT",
                appt.getId().toString(), "Scheduled appointment on " + req.getAppointmentDate() + " at " + startTime);

        if (patient.getUser() != null) {
            notificationService.notifyUser(org.getId(), patient.getUser(), "APPOINTMENT_REMINDER",
                    "Appointment Scheduled",
                    "Your appointment at " + branch.getName() + " is scheduled for " + req.getAppointmentDate() + " at " + startTime,
                    appt.getId());
        }

        return toResponse(appt);
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse updateAppointment(
            UUID appointmentId,
            AppointmentDtos.UpdateAppointmentRequest req
    ) {
        tenantAccessService.requireClinicMember();
        UUID orgId = tenantAccessService.requireOrganizationId();
        tenantAccessService.requireActiveSubscription(orgId);

        Appointment appt = appointmentRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(appointmentId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        tenantAccessService.requireBranchPermission(appt.getBranch().getId(), "APPOINTMENT_MANAGE");

        if (req.getBranchId() != null && !req.getBranchId().equals(appt.getBranch().getId())) {
            tenantAccessService.requireBranchPermission(req.getBranchId(), "APPOINTMENT_MANAGE");
            Branch newBranch = branchRepository.findByIdAndOrganization_IdAndDeletedAtIsNull(req.getBranchId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
            appt.setBranch(newBranch);
        }

        if (req.getDentalServiceId() != null) {
            DentalService ds = dentalServiceRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(req.getDentalServiceId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Dental service not found"));
            appt.setDentalService(ds);
            appt.setServiceNameSnapshot(ds.getName());
        } else if (req.getServiceName() != null) {
            appt.setServiceNameSnapshot(req.getServiceName());
        }

        LocalDate date = req.getAppointmentDate() != null ? req.getAppointmentDate() : appt.getAppointmentDate();
        LocalTime start = req.getStartTime() != null ? req.getStartTime() : appt.getStartTime();
        LocalTime end = req.getEndTime() != null ? req.getEndTime() : appt.getEndTime();
        if (!end.isAfter(start)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "End time must be after start time");
        }

        if ("PENDING".equals(appt.getStatus()) || "CONFIRMED".equals(appt.getStatus())) {
            validateNoDoubleBooking(orgId, appt.getDoctorUser().getId(), date, start, end, appt.getId());
        }

        appt.setAppointmentDate(date);
        appt.setStartTime(start);
        appt.setEndTime(end);
        if (req.getNotes() != null) {
            appt.setNotes(req.getNotes());
        }
        appt = appointmentRepository.save(appt);

        auditLogService.log(orgId, appt.getBranch().getId(), "APPOINTMENT_RESCHEDULED", "APPOINTMENT",
                appt.getId().toString(), "Updated appointment to " + date + " " + start);
        return toResponse(appt);
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse updateStatus(
            UUID appointmentId,
            AppointmentDtos.UpdateAppointmentStatusRequest req
    ) {
        AuthenticatedUser auth = tenantAccessService.requireClinicMember();
        UUID orgId = auth.getOrganizationId();
        tenantAccessService.requireActiveSubscription(orgId);

        Appointment appt = appointmentRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(appointmentId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        String nextStatus = req.getStatus().trim().toUpperCase();
        if (!VALID_STATUSES.contains(nextStatus)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid appointment status: " + nextStatus);
        }

        String requiredPermission = ("CONFIRMED".equals(nextStatus) || "NO_SHOW".equals(nextStatus))
                ? "APPOINTMENT_CONFIRM"
                : ("COMPLETED".equals(nextStatus) ? "PATIENT_CHECKIN" : "APPOINTMENT_MANAGE");
        if (!auth.hasBranchPermission(appt.getBranch().getId(), requiredPermission)
                && !auth.hasBranchPermission(appt.getBranch().getId(), "APPOINTMENT_MANAGE")) {
            tenantAccessService.requireBranchPermission(appt.getBranch().getId(), requiredPermission);
        }

        if (("PENDING".equals(nextStatus) || "CONFIRMED".equals(nextStatus))
                && ("CANCELLED".equals(appt.getStatus()) || "NO_SHOW".equals(appt.getStatus()))) {
            validateNoDoubleBooking(orgId, appt.getDoctorUser().getId(),
                    appt.getAppointmentDate(), appt.getStartTime(), appt.getEndTime(), appt.getId());
        }

        String prev = appt.getStatus();
        appt.setStatus(nextStatus);
        if ("CANCELLED".equals(nextStatus)) {
            appt.setCancellationReason(req.getReason());
        }
        appt = appointmentRepository.save(appt);

        User actor = userRepository.findByIdAndDeletedAtIsNull(auth.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        recordStatusHistory(orgId, appt, prev, nextStatus, actor, req.getReason());
        auditLogService.log(orgId, appt.getBranch().getId(), "APPOINTMENT_STATUS_CHANGED", "APPOINTMENT",
                appt.getId().toString(), prev + " -> " + nextStatus);

        if (appt.getPatient().getUser() != null) {
            String notifType = "CANCELLED".equals(nextStatus) ? "APPOINTMENT_CANCELLED"
                    : ("CONFIRMED".equals(nextStatus) ? "APPOINTMENT_CONFIRMED" : "APPOINTMENT_REMINDER");
            notificationService.notifyUser(orgId, appt.getPatient().getUser(), notifType,
                    "Appointment " + nextStatus.replace('_', ' '),
                    "Your appointment on " + appt.getAppointmentDate() + " at " + appt.getStartTime() + " is now " + nextStatus,
                    appt.getId());
        }

        return toResponse(appt);
    }

    public void validateNoDoubleBooking(
            UUID organizationId,
            UUID doctorUserId,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            UUID excludeAppointmentId
    ) {
        List<Appointment> conflicts = appointmentRepository.findOverlappingDoctorSlots(
                organizationId, doctorUserId, date, startTime, endTime, excludeAppointmentId);
        if (!conflicts.isEmpty()) {
            Appointment conflict = conflicts.get(0);
            throw new ConflictException(
                    "Double booking prevented: Doctor already has an active appointment ("
                            + conflict.getStartTime() + " - " + conflict.getEndTime() + ") on " + date);
        }
    }

    public void recordStatusHistory(UUID orgId, Appointment appt, String from, String to, User actor, String reason) {
        AppointmentStatusHistory h = new AppointmentStatusHistory();
        h.setOrganizationId(orgId);
        h.setAppointment(appt);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setChangedByUser(actor);
        h.setReason(reason);
        statusHistoryRepository.save(h);
    }

    public AppointmentDtos.AppointmentResponse toResponse(Appointment a) {
        return AppointmentDtos.AppointmentResponse.builder()
                .id(a.getId())
                .branchId(a.getBranch().getId())
                .branchName(a.getBranch().getName())
                .patientId(a.getPatient().getId())
                .patientName(a.getPatient().getFullName())
                .patientPhone(a.getPatient().getPhone())
                .doctorUserId(a.getDoctorUser().getId())
                .doctorName(a.getDoctorUser().getFullName())
                .dentalServiceId(a.getDentalService() != null ? a.getDentalService().getId() : null)
                .serviceName(a.getServiceNameSnapshot())
                .appointmentDate(a.getAppointmentDate())
                .startTime(a.getStartTime())
                .endTime(a.getEndTime())
                .status(a.getStatus())
                .notes(a.getNotes())
                .cancellationReason(a.getCancellationReason())
                .createdAt(a.getCreatedAt())
                .build();
    }
}

