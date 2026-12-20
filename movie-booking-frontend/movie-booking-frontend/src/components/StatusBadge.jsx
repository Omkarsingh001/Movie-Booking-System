const LABELS = {
  CONFIRMED: "Confirmed",
  CANCELLED: "Cancelled",
  PENDING: "Awaiting payment",
  EXPIRED: "Expired",
  RELEASED: "Released",
  CREATED: "Created",
  PAID: "Paid",
  FAILED: "Failed",
  REFUNDED: "Refunded",
};

function StatusBadge({ status }) {
  if (!status) return <span className="muted">-</span>;
  return (
    <span className={`status-badge ${status.toLowerCase()}`}>
      {LABELS[status] || status}
    </span>
  );
}

export default StatusBadge;