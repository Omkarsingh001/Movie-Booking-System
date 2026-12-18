import { Link } from "react-router-dom";
import "../styles/Hero.css";

function Hero({ movie }) {
  if (!movie) return null;

  const poster = movie.posterUrl || "/posters/placeholder.svg";

  return (
    <section className="hero" style={{ "--bg-img": `url(${poster})` }}>
      <div className="hero-content">
        <span className="badge">⭐ Featured</span>
        <h1>{movie.title}</h1>
        <p className="hero-meta">
          {movie.genre} • {movie.language} • {movie.durationMinutes} min
        </p>
        <p className="hero-desc">{movie.description}</p>
        <Link to={`/movies/${movie.id}`} className="btn btn-primary">
          View Details
        </Link>
      </div>
      <img className="hero-poster" src={poster} alt={movie.title} />
    </section>
  );
}

export default Hero;