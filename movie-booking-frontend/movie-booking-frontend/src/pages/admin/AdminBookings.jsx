import { useEffect, useState } from "react";
import { getAdminBookings } from "../../api/adminApi";
import Pagination from "../../components/Pagination";
import StatusBadge from "../../components/StatusBadge";
import { useDebounce } from "../../hooks/useDebounce";
import { formatDateTime } from "../../utils/dateUtils";

const PAGE_SIZE = 10;
const STATUSES = ["CONFIRMED", "PENDING", "CANCELLED", "EXPIRED", "RELEASED"];

function AdminBookings() {
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState("");
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);

  const debouncedSearch = useDebounce(search);

  useEffect(() => {
    let cancelled = false;

    getAdminBookings({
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
        if (!cancelled) setError("Could not load bookings.");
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
        <h1>Bookings</h1>
      </div>

      <div className="toolbar">
        <input
          type="text"
          placeholder="Search by reference, customer or movie..."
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
                  <th>Reference</th>
                  <th>Customer</th>
                  <th>Movie</th>
                  <th>Show time</th>
                  <th>Seats</th>
                  <th>Amount</th>
                  <th>Booking</th>
                  <th>Payment</th>
                  <th>Created</th>
                </tr>
              </thead>
              <tbody>
                {data.content.length === 0 ? (
                  <tr>
                    <td colSpan="9" className="status">No bookings found.</td>
                  </tr>
                ) : (
                  data.content.map((b) => (
                    <tr key={b.id}>
                      <td className="mono">{b.reference}</td>
                      <td>
                        {b.customerName}
                        <span className="cell-sub">{b.customerEmail}</span>
                      </td>
                      <td>
                        {b.movieTitle}
                        <span className="cell-sub">{b.cinemaName} • {b.screenName}</span>
                      </td>
                      <td>{formatDateTime(b.showStartTime)}</td>
                      <td>
                        {b.seats}
                        <span className="cell-sub">{b.seatCount} seat(s)</span>
                      </td>
                      <td>₹{Number(b.totalAmount).toFixed(2)}</td>
                      <td><StatusBadge status={b.status} /></td>
                      <td><StatusBadge status={b.paymentStatus} /></td>
                      <td>{formatDateTime(b.createdAt)}</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>

          <p className="table-footer">{data.totalElements} booking(s) found</p>
          <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />
        </>
      )}
    </div>
  );
}

export default AdminBookings;