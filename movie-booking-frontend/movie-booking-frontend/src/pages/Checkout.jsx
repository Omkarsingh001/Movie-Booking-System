import { useEffect, useState } from "react";
import { Link, Navigate, useNavigate, useParams } from "react-router-dom";
import { getBooking, releaseHold } from "../api/bookingApi";
import { createOrder, verifyPayment, reportPaymentFailure } from "../api/paymentApi";
import { useAuth } from "../hooks/useAuth";
import { loadRazorpay } from "../utils/razorpay";
import { getErrorMessage } from "../utils/errorUtils";
import { formatTime } from "../utils/dateUtils";
import "../styles/Checkout.css";

function formatCountdown(totalSeconds) {
  const minutes = String(Math.floor(totalSeconds / 60)).padStart(2, "0");
  const seconds = String(totalSeconds % 60).padStart(2, "0");
  return `${minutes}:${seconds}`;
}

function capitalize(text) {
  return text.charAt(0) + text.slice(1).toLowerCase();
}

function Checkout() {
  const { bookingId } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();

  const [booking, setBooking] = useState(null);
  const [secondsLeft, setSecondsLeft] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [paying, setPaying] = useState(false);
  const [payError, setPayError] = useState("");

  const applyBooking = (data) => {
    setBooking(data);
    setSecondsLeft(data.secondsRemaining);
  };

  useEffect(() => {
    getBooking(bookingId)
      .then((res) => applyBooking(res.data))
      .catch((err) =>
        setError(err.response?.status === 404 ? "Booking not found." : "Could not load your booking.")
      )
      .finally(() => setLoading(false));
  }, [bookingId]);

  const isPending = booking?.status === "PENDING";

  useEffect(() => {
    if (!isPending) return;
    const timer = setInterval(() => {
      setSecondsLeft((s) => Math.max(0, s - 1));
    }, 1000);
    return () => clearInterval(timer);
  }, [isPending]);

  if (loading) return <p className="status">Loading your booking...</p>;
  if (error) return <p className="status error">{error}</p>;

  // already paid: go straight to the ticket
  if (booking.status === "CONFIRMED") {
    return <Navigate to={`/bookings/${booking.id}`} replace />;
  }

  const expired = booking.status === "EXPIRED" || (isPending && secondsLeft === 0);

  const leave = async (path) => {
    try {
      await releaseHold(booking.id);
    } catch {
      // already released or expired
    }
    navigate(path);
  };

  const handlePay = async () => {
    setPayError("");
    setPaying(true);

    try {
      const loaded = await loadRazorpay();
      if (!loaded) {
        setPayError("Could not load the payment window. Check your internet connection.");
        setPaying(false);
        return;
      }

      // 1. the server creates the order and decides the amount
      const { data: order } = await createOrder(booking.id);

      // the server may have extended the hold while you pay: refresh the timer
      getBooking(booking.id).then((res) => applyBooking(res.data)).catch(() => {});

      // 2. open the Razorpay popup
      const rzp = new window.Razorpay({
        key: order.keyId,
        amount: order.amount,
        currency: order.currency,
        name: "CineBook",
        description: `${booking.movieTitle} • ${booking.seats.length} ticket(s)`,
        order_id: order.orderId,
        prefill: { name: user.fullName, email: user.email },
        theme: { color: "#ff4d5a" },

        // 3. payment finished in the popup: the SERVER verifies it
        handler: async (response) => {
          try {
            const res = await verifyPayment({
              razorpayOrderId: response.razorpay_order_id,
              razorpayPaymentId: response.razorpay_payment_id,
              razorpaySignature: response.razorpay_signature,
            });

            if (res.data.bookingStatus === "CONFIRMED") {
              navigate(`/bookings/${res.data.bookingId}?paid=1`, { replace: true });
            } else {
              setPayError(
                "Your payment arrived after the seat hold expired, so it was refunded automatically."
              );
              setPaying(false);
            }
          } catch (err) {
            setPayError(getErrorMessage(err));
            setPaying(false);
          }
        },

        modal: {
          ondismiss: () => setPaying(false),
        },
      });

      // a failed attempt: the popup stays open so the customer can retry
      rzp.on("payment.failed", (resp) => {
        const reason = resp.error?.description || "Payment failed";
        reportPaymentFailure({ razorpayOrderId: order.orderId, reason }).catch(() => {});
        setPayError(`${reason}. You can try again.`);
      });

      rzp.open();
    } catch (err) {
      setPayError(getErrorMessage(err));
      setPaying(false);
    }
  };

  if (expired) {
    return (
      <div className="checkout-state">
        <h1>⏰ Your hold has expired</h1>
        <p>The seats were released so other people can book them.</p>
        <Link to={`/shows/${booking.showId}/seats`} className="btn btn-primary">
          Choose seats again
        </Link>
      </div>
    );
  }

  if (!isPending) {
    return (
      <div className="checkout-state">
        <h1>This booking is no longer active</h1>
        <p>Reference: {booking.reference}</p>
        <Link to="/" className="btn btn-primary">Back to movies</Link>
      </div>
    );
  }

  const showDate = new Date(booking.showStartTime).toLocaleDateString("en-IN", {
    weekday: "short",
    day: "numeric",
    month: "short",
  });

  return (
    <div>
      <h1>Checkout</h1>

      <div className="checkout-layout">
        <div className="checkout-card">
          <h2>{booking.movieTitle}</h2>
          <p className="muted">{booking.cinemaName} • {booking.screenName}</p>
          <p className="muted">{showDate} • {formatTime(booking.showStartTime)}</p>

          <h3>Your seats</h3>
          <ul className="seat-list">
            {booking.seats.map((seat) => (
              <li key={seat.seatId}>
                <span>
                  <strong>{seat.rowLabel}{seat.seatNumber}</strong>
                  <span className="muted"> • {capitalize(seat.seatType)}</span>
                </span>
                <span>₹{Number(seat.price).toFixed(2)}</span>
              </li>
            ))}
          </ul>
        </div>

        <div className="checkout-card">
          <div className={`timer ${secondsLeft <= 60 ? "urgent" : ""}`}>
            <span className="muted">Seats held for</span>
            <strong>{formatCountdown(secondsLeft)}</strong>
          </div>

          <div className="total-row">
            <span>Total</span>
            <strong>₹{Number(booking.totalAmount).toFixed(2)}</strong>
          </div>
          <p className="muted small">Booking reference: {booking.reference}</p>

          {payError && <p className="pay-error">{payError}</p>}

          <button className="btn btn-primary full" onClick={handlePay} disabled={paying}>
            {paying ? "Processing..." : `Pay ₹${Number(booking.totalAmount).toFixed(2)}`}
          </button>
          <button
            className="btn btn-outline full"
            onClick={() => leave(`/shows/${booking.showId}/seats`)}
            disabled={paying}
          >
            Change seats
          </button>
          <button className="link-btn" onClick={() => leave("/")} disabled={paying}>
            Cancel booking
          </button>
        </div>
      </div>
    </div>
  );
}

export default Checkout;