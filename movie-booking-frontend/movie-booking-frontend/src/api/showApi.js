import api from "./axiosConfig";

export const searchShows = (movieId, city, date) =>
  api.get("/shows", {
    params: { movieId, city: city || undefined, date },
  });

export const getShowById = (id) => api.get(`/shows/${id}`);
export const getShowSeats = (showId) => api.get(`/shows/${showId}/seats`);