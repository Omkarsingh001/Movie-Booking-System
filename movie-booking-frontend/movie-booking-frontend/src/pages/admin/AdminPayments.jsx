import { useEffect, useState } from "react";
import { getAdminPayments } from "../../api/adminApi";
import Pagination from "../../components/Pagination";
import StatusBadge from "../../components/StatusBadge";
import { useDebounce } from "../../hooks/useDebounce";
import { formatDateTime } from "../../utils/dateUtils";

const PAGE_SIZE = 10;
const STATUSES = ["CREATED", "PAID", "FAILED", "REFUNDED"];

function AdminPayments() {
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState("");
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);

  const debouncedSearch = useDebounce(search);

  useEffect(() => {
    let cancelled = false;

    getAdminPayments({
      search: debouncedSearch || undefined,
      status: status || undefined,
      page,
      size: PAGE_SIZE,
    })
      .then((res) => {
        if (!cancelled) {
          setData(res.data);
          setError(null);
        }
      })
      .catch(() => {
        if (!cancelled) setError("Could not load payments.");
      });

    return () => {
      cancelled = true;
    };
  }, [debouncedSearch, status, page]);

  const handleSearch = (e) => {
    setSearch(e.target.value);
    setPage(0);
  };

  const handleStatus = (e) => {
    setStatus(e.target.value);
    setPage(0);
  };

  return (
    <div>
      <div className="admin-header">
        <h1>Payments</h1>
      </div>

      <div className="toolbar">
        <input
          type="text"
          placeholder="Search by booking, customer or Razorpay id..."
          value={search}
          onChange={handleSearch}
        />
        <select value={status} onChange={handleStatus}>
          <option value="">All statuses</option>
          {STATUSES.map((s) => (
            <option key={s} value={s}>{s}</option>
          ))}
        </select>
      </div>

      {error && <p className="status error">{error}</p>}
      {!data && !error && <p className="status">Loading...</p>}

      {data && (
        <>
          <div className="table-wrap">
            <table className="admin-table">
              <thead>
                <tr>
                  <th>Booking</th>
                  <th>Customer</th>
                  <th>Razorpay order</th>
                  <th>Razorpay payment</th>
                  <th>Amount</th>
                  <th>Status</th>
                  <th>Created</th>
                  <th>Note</th>
                </tr>
              </thead>
              <tbody>
                {data.content.length === 0 ? (
                  <tr>
                    <td colSpan="8" className="status">No payments found.</td>
                  </tr>
                ) : (
                  data.content.map((p) => (
                    <tr key={p.id}>
                      <td className="mono">{p.bookingReference}</td>
                      <td>{p.customerEmail}</td>
                      <td className="mono">{p.razorpayOrderId}</td>
                      <td className="mono">{p.razorpayPaymentId || "-"}</td>
                      <td>₹{Number(p.amount).toFixed(2)}</td>
                      <td><StatusBadge status={p.status} /></td>
                      <td>{formatDateTime(p.createdAt)}</td>
                      <td>
                        {p.status === "FAILED" && p.failureReason}
                        {p.status === "REFUNDED" && `Refunded ${formatDateTime(p.refundedAt)}`}
                        {p.status === "PAID" && `Paid ${formatDateTime(p.paidAt)}`}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>

          <p className="table-footer">{data.totalElements} payment(s) found</p>
          <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />
        </>
      )}
    </div>
  );
}

export default AdminPayments;