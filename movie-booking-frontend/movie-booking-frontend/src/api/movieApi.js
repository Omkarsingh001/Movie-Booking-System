import api from "./axiosConfig";

export const getAllMovies = () => api.get("/movies");

export const getMovieById = (id) => api.get(`/movies/${id}`);