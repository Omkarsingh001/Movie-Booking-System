import { useCallback, useEffect, useState } from "react";
import { useParams, Link, useNavigate, useLocation } from "react-router-dom";
import { getShowById, getShowSeats } from "../api/showApi";
import { createHold } from "../api/bookingApi";
import { useAuth } from "../hooks/useAuth";
import { formatTime } from "../utils/dateUtils";
import { getErrorMessage } from "../utils/errorUtils";
import "../styles/SeatSelection.css";

const MAX_SEATS = 6;
const REFRESH_MS = 15000;

function SeatSelection() {
  const { id } = useParams();
  const { user } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [show, setShow] = useState(null);
  const [seats, setSeats] = useState([]);
  const [selected, setSelected] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [message, setMessage] = useState("");
  const [holding, setHolding] = useState(false);

  // fetch the latest seat status and drop any selected seat that is no longer available
  const refreshSeats = useCallback(async () => {
    const res = await getShowSeats(id);
    setSeats(res.data);
    const available = new Set(
      res.data.filter((s) => s.status === "AVAILABLE").map((s) => s.seatId)
    );
    setSelected((prev) => prev.filter((seatId) => available.has(seatId)));
  }, [id]);

  useEffect(() => {
    setLoading(true);
    setError(null);

    Promise.all([getShowById(id), refreshSeats()])
      .then(([showRes]) => setShow(showRes.data))
      .catch((err) =>
        setError(err.response?.status === 404 ? "Show not found." : "Could not load seats.")
      )
      .finally(() => setLoading(false));

    // keep the map fresh so you see seats other people take
    const timer = setInterval(() => {
      refreshSeats().catch(() => {});
    }, REFRESH_MS);

    return () => clearInterval(timer);
  }, [id, refreshSeats]);

  const toggleSeat = (seat) => {
    if (seat.status !== "AVAILABLE") return;
    setMessage("");

    if (selected.includes(seat.seatId)) {
      setSelected(selected.filter((seatId) => seatId !== seat.seatId));
    } else if (selected.length >= MAX_SEATS) {
      setMessage(`You can select up to ${MAX_SEATS} seats.`);
    } else {
      setSelected([...selected, seat.seatId]);
    }
  };

  const handleProceed = async () => {
    if (!user) {
      navigate("/login", { state: { from: location } });
      return;
    }

    setHolding(true);
    setMessage("");
    try {
      const res = await createHold({ showId: show.id, seatIds: selected });
      navigate(`/checkout/${res.data.id}`);
    } catch (err) {
      setMessage(getErrorMessage(err));
      await refreshSeats().catch(() => {});   // show what is really free now
    } finally {
      setHolding(false);
    }
  };

  if (loading) return <p className="status">Loading seats...</p>;
  if (error) return <p className="status error">{error}</p>;

  // group the flat list into rows
  const rows = Object.entries(
    seats.reduce((acc, seat) => {
      (acc[seat.rowLabel] ||= []).push(seat);
      return acc;
    }, {})
  );

  const selectedSeats = seats.filter((s) => selected.includes(s.seatId));
  const total = selectedSeats.reduce((sum, s) => sum + Number(s.price), 0);

  return (
    <div>
      <Link to={`/movies/${show.movieId}`} className="back-link">← Back to showtimes</Link>

      <div className="seat-header">
        <h1>{show.movieTitle}</h1>
        <p>
          {show.cinemaName}, {show.city} • {show.screenName} •{" "}
          {new Date(show.startTime).toLocaleDateString("en-IN", {
            weekday: "short",
            day: "numeric",
            month: "short",
          })}{" "}
          • {formatTime(show.startTime)}
        </p>
      </div>

      <div className="screen-bar"></div>
      <p className="screen-label">SCREEN THIS WAY</p>

      <div className="seat-map">
        {rows.map(([rowLabel, rowSeats]) => (
          <div key={rowLabel} className="seat-row">
            <span className="row-label">{rowLabel}</span>
            {rowSeats.map((seat) => {
              const isSelected = selected.includes(seat.seatId);
              return (
                <button
                  key={seat.seatId}
                  className={`seat ${seat.seatType.toLowerCase()} ${seat.status.toLowerCase()} ${isSelected ? "selected" : ""}`}
                  disabled={seat.status !== "AVAILABLE"}
                  onClick={() => toggleSeat(seat)}
                  title={`${seat.rowLabel}${seat.seatNumber} • ${seat.seatType} • ₹${seat.price}`}
                >
                  {seat.seatNumber}
                </button>
              );
            })}
            <span className="row-label">{rowLabel}</span>
          </div>
        ))}
      </div>

      <div className="legend">
        <span className="legend-item"><span className="seat"></span> Available</span>
        <span className="legend-item"><span className="seat premium"></span> Premium</span>
        <span className="legend-item"><span className="seat selected"></span> Selected</span>
        <span className="legend-item"><span className="seat booked"></span> Taken</span>
      </div>

      <div className="summary-bar">
        <div>
          {selectedSeats.length === 0 ? (
            <span className="muted">Select your seats</span>
          ) : (
            <>
              <strong>{selectedSeats.map((s) => `${s.rowLabel}${s.seatNumber}`).join(", ")}</strong>
              <span className="muted"> • {selectedSeats.length} ticket(s) • ₹{total.toFixed(2)}</span>
            </>
          )}
          {message && <p className="seat-message">{message}</p>}
        </div>
        <button
          className="btn btn-primary"
          disabled={selected.length === 0 || holding}
          onClick={handleProceed}
        >
          {holding ? "Holding seats..." : "Proceed"}
        </button>
      </div>
    </div>
  );
}

export default SeatSelection;