import api from "./axiosConfig";

export const getAllCinemas = () => api.get("/cinemas");