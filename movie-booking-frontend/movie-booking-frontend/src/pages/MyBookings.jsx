import { useEffect, useState } from "react";
import { getMyBookings } from "../api/bookingApi";
import BookingCard from "../components/BookingCard";
import "../styles/Bookings.css";

function MyBookings() {
  const [bookings, setBookings] = useState([]);
  const [tab, setTab] = useState("upcoming");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    getMyBookings()
      .then((res) => setBookings(res.data))
      .catch(() => setError("Could not load your bookings."))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <p className="status">Loading your bookings...</p>;
  if (error) return <p className="status error">{error}</p>;

  const now = new Date();
  const byShowTime = (a, b) => new Date(a.showStartTime) - new Date(b.showStartTime);

  const groups = {
    upcoming: bookings
      .filter((b) => b.status === "CONFIRMED" && new Date(b.showStartTime) > now)
      .sort(byShowTime),
    past: bookings
      .filter((b) => b.status === "CONFIRMED" && new Date(b.showStartTime) <= now)
      .sort((a, b) => byShowTime(b, a)),
    cancelled: bookings.filter((b) => b.status === "CANCELLED"),
  };

  const labels = { upcoming: "Upcoming", past: "Past", cancelled: "Cancelled" };
  const current = groups[tab];

  return (
    <div>
      <h1>My Bookings</h1>

      <div className="tabs">
        {Object.keys(groups).map((key) => (
          <button
            key={key}
            className={`chip ${tab === key ? "active" : ""}`}
            onClick={() => setTab(key)}
          >
            {labels[key]} ({groups[key].length})
          </button>
        ))}
      </div>

      {current.length === 0 ? (
        <p className="status">No {labels[tab].toLowerCase()} bookings.</p>
      ) : (
        <div className="booking-list">
          {current.map((b) => (
            <BookingCard key={b.id} booking={b} />
          ))}
        </div>
      )}
    </div>
  );
}

export default MyBookings;