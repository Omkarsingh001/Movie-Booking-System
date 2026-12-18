import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { getAllCinemas } from "../api/cinemaApi";
import { searchShows } from "../api/showApi";
import { getNextDays, toDateString, formatTime } from "../utils/dateUtils";
import "../styles/Showtimes.css";

const DAYS = getNextDays(7);

function Showtimes({ movieId }) {
  const [cities, setCities] = useState([]);
  const [city, setCity] = useState("");
  const [date, setDate] = useState(toDateString(DAYS[0]));
  const [shows, setShows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  // load the list of cities once
  useEffect(() => {
    getAllCinemas()
      .then((res) => setCities([...new Set(res.data.map((c) => c.city))]))
      .catch(() => {});
  }, []);

  // reload shows whenever the movie, city or date changes
  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError(null);

    searchShows(movieId, city, date)
      .then((res) => {
        if (!cancelled) setShows(res.data);
      })
      .catch(() => {
        if (!cancelled) setError("Could not load showtimes.");
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [movieId, city, date]);

  // group the flat list of shows by cinema
  const grouped = Object.values(
    shows.reduce((acc, show) => {
      if (!acc[show.cinemaId]) {
        acc[show.cinemaId] = {
          cinemaId: show.cinemaId,
          cinemaName: show.cinemaName,
          city: show.city,
          shows: [],
        };
      }
      acc[show.cinemaId].shows.push(show);
      return acc;
    }, {})
  );

  return (
    <div className="showtimes-picker">
      <div className="date-strip">
        {DAYS.map((day) => {
          const value = toDateString(day);
          return (
            <button
              key={value}
              className={`date-btn ${date === value ? "active" : ""}`}
              onClick={() => setDate(value)}
            >
              <span className="date-weekday">
                {day.toLocaleDateString("en-IN", { weekday: "short" })}
              </span>
              <span className="date-day">{day.getDate()}</span>
              <span className="date-month">
                {day.toLocaleDateString("en-IN", { month: "short" })}
              </span>
            </button>
          );
        })}
      </div>

      <select
        className="city-select"
        value={city}
        onChange={(e) => setCity(e.target.value)}
      >
        <option value="">All cities</option>
        {cities.map((c) => (
          <option key={c} value={c}>{c}</option>
        ))}
      </select>

      {loading && <p className="status">Loading showtimes...</p>}
      {error && <p className="status error">{error}</p>}

      {!loading && !error && grouped.length === 0 && (
        <p className="status">No shows on this date. Try another day or city.</p>
      )}

      {!loading && !error &&
        grouped.map((cinema) => (
          <div key={cinema.cinemaId} className="cinema-row">
            <div className="cinema-name">
              <h3>{cinema.cinemaName}</h3>
              <span>{cinema.city}</span>
            </div>
            <div className="time-buttons">
              {cinema.shows.map((show) => (
                <Link key={show.id} to={`/shows/${show.id}/seats`} className="time-btn">
                  <span className="time-btn-time">{formatTime(show.startTime)}</span>
                  <span className="time-btn-price">₹{show.price}</span>
                </Link>
              ))}
            </div>
          </div>
        ))}
    </div>
  );
}

export default Showtimes;