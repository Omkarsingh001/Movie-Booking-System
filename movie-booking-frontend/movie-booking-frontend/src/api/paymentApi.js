import api from "./axiosConfig";

export const createOrder = (bookingId) => api.post("/payments/orders", { bookingId });
export const verifyPayment = (data) => api.post("/payments/verify", data);
export const reportPaymentFailure = (data) => api.post("/payments/failure", data);