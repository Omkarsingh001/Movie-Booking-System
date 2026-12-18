import { Link } from "react-router-dom";
import StatusBadge from "./StatusBadge";
import { formatShowDate, formatTime } from "../utils/dateUtils";

function BookingCard({ booking }) {
  const seatLabels = booking.seats.map((s) => `${s.rowLabel}${s.seatNumber}`).join(", ");

  return (
    <Link to={`/bookings/${booking.id}`} className="booking-card">
      <div>
        <h3>{booking.movieTitle}</h3>
        <p className="muted">{booking.cinemaName} • {booking.screenName}</p>
        <p className="muted">
          {formatShowDate(booking.showStartTime)} • {formatTime(booking.showStartTime)}
        </p>
        <p>Seats: <strong>{seatLabels}</strong></p>
      </div>

      <div className="booking-card-side">
        <StatusBadge status={booking.status} />
        <strong>₹{Number(booking.totalAmount).toFixed(2)}</strong>
        <span className="muted small">{booking.reference}</span>
      </div>
    </Link>
  );
}

export default BookingCard;