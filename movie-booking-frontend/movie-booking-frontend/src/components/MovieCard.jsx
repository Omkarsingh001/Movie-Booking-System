import { Link } from "react-router-dom";
import "../styles/MovieCard.css";

const PLACEHOLDER = "/posters/placeholder.svg";

function MovieCard({ movie }) {
  return (
    <Link to={`/movies/${movie.id}`} className="movie-card">
      <div className="movie-card-poster">
        <img
          src={movie.posterUrl || PLACEHOLDER}
          alt={movie.title}
          onError={(e) => {
            e.target.onerror = null;
            e.target.src = PLACEHOLDER;
          }}
        />
        <span className="badge card-badge">{movie.durationMinutes} min</span>
        <div className="movie-card-overlay">
          <span className="btn btn-primary btn-sm">Book Now</span>
        </div>
      </div>
      <div className="movie-card-info">
        <h3>{movie.title}</h3>
        <p>{movie.genre} • {movie.language}</p>
      </div>
    </Link>
  );
}

export default MovieCard;