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

export interface UserProfile {
  id: string;
  email: string;
  phone: string;
  fullName: string;
  role: string;
  organizationId?: string;
  organizationName?: string;
  clinicCode?: string;
  subscriptionStatus?: string;
  activePlanCode?: string;
  activePlanName?: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  user: UserProfile;
}

export interface CheckoutOrderResponse {
  paymentId: string;
  razorpayOrderId: string;
  razorpayKeyId: string;
  amountPaise: number;
  amountInr: number;
  currency: string;
  planName: string;
  billingCycle: 'MONTHLY' | 'YEARLY';
  testMode: boolean;
  testPaymentIdHint?: string;
  testSignatureHint?: string;
}

