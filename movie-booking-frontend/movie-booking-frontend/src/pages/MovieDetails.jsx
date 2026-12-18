import { useEffect, useState } from "react";
import { useParams, Link } from "react-router-dom";
import { getMovieById } from "../api/movieApi";
import "../styles/MovieDetails.css";
import Showtimes from "../components/Showtimes";

const PLACEHOLDER = "/posters/placeholder.svg";

function MovieDetails() {
  const { id } = useParams();
  const [movie, setMovie] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    setLoading(true);
    setError(null);
    getMovieById(id)
      .then((response) => setMovie(response.data))
      .catch((err) =>
        setError(err.response?.status === 404 ? "Movie not found." : "Could not load movie.")
      )
      .finally(() => setLoading(false));
  }, [id]);

  if (loading) return <p className="status">Loading...</p>;
  if (error) return <p className="status error">{error}</p>;

 return (
  <div className="details-wrap" style={{ "--bg-img": `url(${movie.posterUrl || PLACEHOLDER})` }}>
    <div className="details">
      <img
        className="details-poster"
        src={movie.posterUrl || PLACEHOLDER}
        alt={movie.title}
        onError={(e) => {
          e.target.onerror = null;
          e.target.src = PLACEHOLDER;
        }}
      />

      <div className="details-info">
        <Link to="/" className="back-link">← Back to movies</Link>
        <h1>{movie.title}</h1>

        <div className="details-chips">
          <span className="badge">{movie.genre}</span>
          <span className="badge">{movie.language}</span>
          <span className="badge">{movie.durationMinutes} min</span>
          {movie.releaseDate && <span className="badge">📅 {movie.releaseDate}</span>}
        </div>

        <p className="details-description">{movie.description}</p>

        <a href="#showtimes" className="btn btn-primary">🎟 Book Tickets</a>
      </div>
    </div>

    <section id="showtimes" className="showtimes">
     <h2>Showtimes</h2>
     <Showtimes movieId={movie.id} />
   </section>
  </div>
);
}

export default MovieDetails;