import api from "./api";

export interface ApiEnvelope<T> {
  success: boolean;
  message: string;
  data: T;
}

export interface CreateOrderResponse {
  paymentOrderId: string;
  keyId: string;
  razorpayOrderId: string;
  amountPaise: number;
  currency: string;
  registrationId: string;
}

export interface VerifyPaymentRequest {
  razorpayOrderId: string;
  razorpayPaymentId: string;
  razorpaySignature: string;
}

export interface PaymentDetails {
  id: string;
  registrationId: string;
  razorpayOrderId: string;
  razorpayPaymentId?: string;
  amountPaise: number;
  currency: string;
  status: "CREATED" | "PAID" | "FAILED" | "CANCELLED";
  createdAt: string;
}

export interface TeamMemberSummary {
  studentId: string;
  name: string;
  email: string;
  role: string;
}

export interface RegistrationPaymentSummary {
  registrationId: string;
  hackathonId: string;
  hackathonTitle: string;
  teamId: string;
  teamName: string;
  registrationStatus: string;
  registrationFee: number;
  currency: string;
  teamLeader: boolean;
  alreadyPaid: boolean;
  confirmedPaymentRef?: string;
  members: TeamMemberSummary[];
}

export interface StudentTicket {
  id: string;
  ticketCode: string;
  qrToken: string;
  registrationId: string;
  hackathonId: string;
  studentId: string;
  status: "ACTIVE" | "CHECKED_IN" | "REVOKED" | "EXPIRED";
  createdAt: string;
  checkedInAt?: string;
}

export const paymentTicketApi = {
  getRegistrationSummary: async (registrationId: string) => {
    const res = await api.get<ApiEnvelope<RegistrationPaymentSummary>>(
      `/payments/registration/${registrationId}/summary`
    );
    return res.data.data;
  },

  createOrder: async (registrationId: string) => {
    const res = await api.post<ApiEnvelope<CreateOrderResponse>>("/payments/orders", {
      registrationId,
    });
    return res.data.data;
  },

  verifyPayment: async (payload: VerifyPaymentRequest) => {
    const res = await api.post<ApiEnvelope<PaymentDetails>>("/payments/verify", payload);
    return res.data.data;
  },

  getPaymentById: async (paymentId: string) => {
    const res = await api.get<ApiEnvelope<PaymentDetails>>(`/payments/${paymentId}`);
    return res.data.data;
  },

  getMyPayments: async () => {
    const res = await api.get<ApiEnvelope<PaymentDetails[]>>("/payments/my");
    return res.data.data;
  },

  getPaymentsByRegistration: async (registrationId: string) => {
    const res = await api.get<ApiEnvelope<PaymentDetails[]>>(
      `/payments/registration/${registrationId}`
    );
    return res.data.data;
  },

  getMyTickets: async () => {
    const res = await api.get<ApiEnvelope<StudentTicket[]>>("/tickets/my");
    return res.data.data;
  },

  getTicketsByRegistration: async (registrationId: string) => {
    const res = await api.get<ApiEnvelope<StudentTicket[]>>(
      `/tickets/registration/${registrationId}`
    );
    return res.data.data;
  },

  regenerateTicket: async (ticketId: string) => {
    const res = await api.post<ApiEnvelope<StudentTicket>>(
      `/tickets/${ticketId}/regenerate`
    );
    return res.data.data;
  },
};