import { useEffect, useState } from "react";
import { getAllMovies } from "../api/movieApi";
import MovieCard from "../components/MovieCard";
import Hero from "../components/Hero";
import MovieGridSkeleton from "../components/MovieGridSkeleton";
import "../styles/Home.css";

function Home() {
  const [movies, setMovies] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [search, setSearch] = useState("");
  const [genre, setGenre] = useState("All");
  const [language, setLanguage] = useState("");

  useEffect(() => {
    getAllMovies()
      .then((response) => setMovies(response.data))
      .catch(() => setError("Could not load movies. Is the backend running?"))
      .finally(() => setLoading(false));
  }, []);

  const genres = ["All", ...new Set(movies.map((m) => m.genre))];
  const languages = [...new Set(movies.map((m) => m.language))];

  const filteredMovies = movies.filter(
    (m) =>
      m.title.toLowerCase().includes(search.toLowerCase()) &&
      (genre === "All" || m.genre === genre) &&
      (language === "" || m.language === language)
  );

  if (loading) return <MovieGridSkeleton />;
  if (error) return <p className="status error">{error}</p>;

  return (
    <div>
      <Hero movie={movies[0]} />

      <div className="section-header">
        <h2>Now Showing</h2>
        <span className="count">{filteredMovies.length} movies</span>
      </div>

      <div className="filters">
        <input
          type="text"
          placeholder="🔍 Search movies..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
        <select value={language} onChange={(e) => setLanguage(e.target.value)}>
          <option value="">All languages</option>
          {languages.map((l) => (
            <option key={l} value={l}>{l}</option>
          ))}
        </select>
      </div>

      <div className="chips">
        {genres.map((g) => (
          <button
            key={g}
            className={`chip ${genre === g ? "active" : ""}`}
            onClick={() => setGenre(g)}
          >
            {g}
          </button>
        ))}
      </div>

      {filteredMovies.length === 0 ? (
        <p className="status">No movies match your search.</p>
      ) : (
        <div className="movie-grid">
          {filteredMovies.map((movie) => (
            <MovieCard key={movie.id} movie={movie} />
          ))}
        </div>
      )}
    </div>
  );
}

export default Home;