import api from "./axiosConfig";

export const createHold = (data) => api.post("/bookings/holds", data);
export const getBooking = (id) => api.get(`/bookings/${id}`);
export const releaseHold = (id) => api.delete(`/bookings/holds/${id}`);
export const getMyBookings = () => api.get("/bookings/my");
export const cancelBooking = (id) => api.post(`/bookings/${id}/cancel`);