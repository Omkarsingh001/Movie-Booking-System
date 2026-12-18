import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { getStats } from "../../api/adminApi";

const money = (value) =>
  `₹${Number(value).toLocaleString("en-IN", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;

function AdminDashboard() {
  const [stats, setStats] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    getStats()
      .then((res) => setStats(res.data))
      .catch(() => setError("Could not load statistics."));
  }, []);

  if (error) return <p className="status error">{error}</p>;
  if (!stats) return <p className="status">Loading...</p>;

  const cards = [
    { label: "Net revenue (paid)", value: money(stats.revenue), highlight: true },
    { label: "Refunded", value: money(stats.refunded) },
    { label: "Confirmed bookings", value: stats.confirmedBookings },
    { label: "Upcoming shows", value: stats.upcomingShows },
    { label: "Movies", value: stats.movies },
    { label: "Cinemas", value: stats.cinemas },
    { label: "Screens", value: stats.screens },
    { label: "Customers", value: stats.customers },
  ];

  return (
    <div>
      <div className="admin-header">
        <h1>Dashboard</h1>
      </div>

      <div className="stat-grid">
        {cards.map((card) => (
          <div key={card.label} className={`stat-card ${card.highlight ? "highlight" : ""}`}>
            <span className="stat-label">{card.label}</span>
            <span className="stat-value">{card.value}</span>
          </div>
        ))}
      </div>

      <div className="quick-links">
        <Link to="/admin/shows" className="btn btn-primary btn-sm">Schedule a show</Link>
        <Link to="/admin/movies" className="btn btn-outline btn-sm">Manage movies</Link>
        <Link to="/admin/bookings" className="btn btn-outline btn-sm">View bookings</Link>
      </div>
    </div>
  );
}

export default AdminDashboard;