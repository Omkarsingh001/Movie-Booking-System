import api from "./axiosConfig";

// dashboard and read-only lists
export const getStats = () => api.get("/admin/stats");
export const getAdminBookings = (params) => api.get("/admin/bookings", { params });
export const getAdminPayments = (params) => api.get("/admin/payments", { params });
export const getAdminShows = (params) => api.get("/admin/shows", { params });

// movies
export const createMovie = (data) => api.post("/movies", data);
export const updateMovie = (id, data) => api.put(`/movies/${id}`, data);
export const deleteMovie = (id) => api.delete(`/movies/${id}`);

// cinemas and screens
export const getCinema = (id) => api.get(`/cinemas/${id}`);
export const createCinema = (data) => api.post("/cinemas", data);
export const updateCinema = (id, data) => api.put(`/cinemas/${id}`, data);
export const deleteCinema = (id) => api.delete(`/cinemas/${id}`);
export const getScreensByCinema = (cinemaId) => api.get(`/cinemas/${cinemaId}/screens`);
export const createScreen = (cinemaId, data) => api.post(`/cinemas/${cinemaId}/screens`, data);
export const deleteScreen = (id) => api.delete(`/screens/${id}`);
export const generateSeats = (screenId, data) => api.post(`/screens/${screenId}/seats/generate`, data);

// shows
export const createShow = (data) => api.post("/admin/shows", data);
export const deleteShow = (id) => api.delete(`/admin/shows/${id}`);