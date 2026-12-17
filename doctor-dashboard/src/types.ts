export interface BranchSummary {
  id: string;
  organizationId?: string;
  name: string;
  branchCode: string;
  address?: string;
  city?: string;
  state?: string;
  postalCode?: string;
  phone?: string;
  email?: string;
  openingTime?: string;
  closingTime?: string;
  workingDays?: string;
  availableDoctors?: string;
  active: boolean;
}

export interface UserProfile {
  id: string;
  email: string;
  phone: string;
  fullName: string;
  role: 'SUPER_ADMIN' | 'DOCTOR' | 'BRANCH_STAFF' | 'PATIENT';
  status: string;
  specialization?: string;
  registrationNumber?: string;
  organizationId?: string;
  organizationName?: string;
  clinicCode?: string;
  subscriptionStatus?: string;
  activePlanCode?: string;
  activePlanName?: string;
  branchPermissions: Record<string, string[]>;
  accessibleBranches: BranchSummary[];
}

export interface DashboardSummary {
  todaysAppointmentsCount: number;
  totalPatientsCount: number;
  pendingAppointmentsCount: number;
  completedAppointmentsCount: number;
  upcomingFollowUpsCount: number;
  activeBranchesCount: number;
  todaysAppointments: AppointmentItem[];
  upcomingAppointments: AppointmentItem[];
  recentPatients: {
    id: string;
    patientCode: string;
    fullName: string;
    phone: string;
    branchName?: string;
    createdAt: string;
  }[];
  recentActivities: {
    id: string;
    action: string;
    resourceType: string;
    details: string;
    createdAt: string;
  }[];
}

export interface PatientSummary {
  id: string;
  organizationId: string;
  primaryBranchId?: string;
  primaryBranchName?: string;
  patientCode: string;
  fullName: string;
  phone: string;
  email?: string;
  dateOfBirth?: string;
  age?: number;
  gender?: string;
  bloodGroup?: string;
  linkedToMobileApp: boolean;
  createdAt: string;
}

export interface AppointmentItem {
  id: string;
  branchId: string;
  branchName: string;
  patientId: string;
  patientName: string;
  patientPhone: string;
  doctorUserId: string;
  doctorName: string;
  dentalServiceId?: string;
  serviceName?: string;
  appointmentDate: string;
  startTime: string;
  endTime: string;
  status: 'PENDING' | 'CONFIRMED' | 'COMPLETED' | 'CANCELLED' | 'NO_SHOW';
  notes?: string;
  cancellationReason?: string;
}

export interface SubscriptionPlan {
  id: string;
  code: string;
  name: string;
  tagline: string;
  description: string;
  monthlyPriceInr: number;
  yearlyPriceInr: number;
  maxBranches: number;
  maxStaffPerBranch: number;
  patientMobileAppEnabled: boolean;
  doctorPatientChatEnabled: boolean;
  xrayDocumentVaultEnabled: boolean;
  followupRemindersEnabled: boolean;
  staffPermissionsEnabled: boolean;
  prioritySupportEnabled: boolean;
  features: string[];
  popular: boolean;
  active: boolean;
  sortOrder: number;
}
