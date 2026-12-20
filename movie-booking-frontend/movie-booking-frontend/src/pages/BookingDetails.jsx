import { useEffect, useState } from "react";
import { Link, useParams, useSearchParams } from "react-router-dom";
import { cancelBooking, getBooking } from "../api/bookingApi";
import StatusBadge from "../components/StatusBadge";
import { formatShowDate, formatTime } from "../utils/dateUtils";
import { getErrorMessage } from "../utils/errorUtils";
import "../styles/Bookings.css";

function BookingDetails() {
  const { id } = useParams();
  const [searchParams] = useSearchParams();
  const justPaid = searchParams.get("paid") === "1";

  const [booking, setBooking] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [cancelling, setCancelling] = useState(false);
  const [actionError, setActionError] = useState("");

  useEffect(() => {
    getBooking(id)
      .then((res) => setBooking(res.data))
      .catch((err) =>
        setError(err.response?.status === 404 ? "Booking not found." : "Could not load this booking.")
      )
      .finally(() => setLoading(false));
  }, [id]);

  const handleCancel = async () => {
    if (!window.confirm("Cancel this booking? Your payment will be refunded.")) return;

    setCancelling(true);
    setActionError("");
    try {
      const res = await cancelBooking(booking.id);
      setBooking(res.data);
    } catch (err) {
      setActionError(getErrorMessage(err));
    } finally {
      setCancelling(false);
    }
  };

  if (loading) return <p className="status">Loading...</p>;
  if (error) return <p className="status error">{error}</p>;

  const seatLabels = booking.seats.map((s) => `${s.rowLabel}${s.seatNumber}`).join(", ");
  const isConfirmed = booking.status === "CONFIRMED";
  const isCancelled = booking.status === "CANCELLED";

  return (
    <div className="ticket-page">
      {justPaid && isConfirmed && (
        <div className="banner-success">
          🎉 Payment successful! Your booking is confirmed.
        </div>
      )}

      <div className="ticket">
        <div className="ticket-top">
          <div>
            <h1>{booking.movieTitle}</h1>
            <p className="muted">{booking.cinemaName} • {booking.screenName}</p>
          </div>
          <StatusBadge status={booking.status} />
        </div>

        <div className="ticket-grid">
          <div>
            <span className="label">Date</span>
            <strong>{formatShowDate(booking.showStartTime)}</strong>
          </div>
          <div>
            <span className="label">Time</span>
            <strong>{formatTime(booking.showStartTime)}</strong>
          </div>
          <div>
            <span className="label">Seats</span>
            <strong>{seatLabels}</strong>
          </div>
          <div>
            <span className="label">{isCancelled ? "Amount" : "Amount paid"}</span>
            <strong>₹{Number(booking.totalAmount).toFixed(2)}</strong>
          </div>
        </div>

        <div className="ticket-divider"></div>

        <div className="ticket-ref">
          <span className="label">Booking reference</span>
          <strong className="reference">{booking.reference}</strong>
          <span className="muted small">
            Booked on {formatShowDate(booking.createdAt)}
          </span>
        </div>

        {isCancelled && (
          <p className="refund-note">
            This booking was cancelled.
            {booking.refundedAmount != null &&
              ` A refund of ₹${Number(booking.refundedAmount).toFixed(2)} has been initiated to your original payment method.`}
          </p>
        )}

        {isConfirmed && (
          <p className="muted small">
            Free cancellation up to 2 hours before the show starts.
          </p>
        )}

        {actionError && <p className="pay-error">{actionError}</p>}

        <div className="ticket-actions no-print">
          {isConfirmed && (
            <button className="btn btn-outline" onClick={() => window.print()}>
              Print ticket
            </button>
          )}
          {booking.cancellable && (
            <button className="btn btn-danger" onClick={handleCancel} disabled={cancelling}>
              {cancelling ? "Cancelling..." : "Cancel booking"}
            </button>
          )}
          {isConfirmed && !booking.cancellable && (
            <span className="muted small">
              This booking can no longer be cancelled.
            </span>
          )}
          <Link to="/bookings" className="link-btn">All my bookings</Link>
        </div>
      </div>
    </div>
  );
}

export default BookingDetails;