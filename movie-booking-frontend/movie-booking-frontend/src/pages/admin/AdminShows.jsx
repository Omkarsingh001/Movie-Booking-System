import { useEffect, useState } from "react";
import {
  getAdminShows,
  createShow,
  deleteShow,
  getScreensByCinema,
} from "../../api/adminApi";
import { getAllMovies } from "../../api/movieApi";
import { getAllCinemas } from "../../api/cinemaApi";
import Modal from "../../components/Modal";
import Pagination from "../../components/Pagination";
import { useDebounce } from "../../hooks/useDebounce";
import { formatDateTime } from "../../utils/dateUtils";
import { getErrorMessage } from "../../utils/errorUtils";

const PAGE_SIZE = 10;

function ShowForm({ onSaved, onCancel }) {
  const [movies, setMovies] = useState([]);
  const [cinemas, setCinemas] = useState([]);
  const [screens, setScreens] = useState([]);
  const [form, setForm] = useState({
    movieId: "",
    cinemaId: "",
    screenId: "",
    startTime: "",
    price: "",
  });
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    Promise.all([getAllMovies(), getAllCinemas()])
      .then(([movieRes, cinemaRes]) => {
        setMovies(movieRes.data);
        setCinemas(cinemaRes.data);
      })
      .catch(() => setError("Could not load movies and cinemas."));
  }, []);

  const change = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  // picking a cinema loads its screens (only screens that already have seats)
  const changeCinema = async (e) => {
    const cinemaId = e.target.value;
    setForm({ ...form, cinemaId, screenId: "" });
    setScreens([]);

    if (cinemaId) {
      try {
        const res = await getScreensByCinema(cinemaId);
        setScreens(res.data.filter((s) => s.seatCount > 0));
      } catch {
        setError("Could not load screens.");
      }
    }
  };

  const submit = async (e) => {
    e.preventDefault();
    setError("");
    setSaving(true);

    // datetime-local gives "2026-11-20T18:30": add seconds for the backend
    const startTime = form.startTime.length === 16 ? `${form.startTime}:00` : form.startTime;

    try {
      await createShow({
        movieId: Number(form.movieId),
        screenId: Number(form.screenId),
        startTime,
        price: Number(form.price),
      });
      onSaved();
    } catch (err) {
      setError(getErrorMessage(err));
      setSaving(false);
    }
  };

  return (
    <form onSubmit={submit}>
      <div className="form-field">
        <label>Movie *</label>
        <select name="movieId" value={form.movieId} onChange={change} required>
          <option value="">Select a movie</option>
          {movies.map((m) => (
            <option key={m.id} value={m.id}>
              {m.title} ({m.durationMinutes} min)
            </option>
          ))}
        </select>
      </div>

      <div className="form-row">
        <div className="form-field">
          <label>Cinema *</label>
          <select name="cinemaId" value={form.cinemaId} onChange={changeCinema} required>
            <option value="">Select a cinema</option>
            {cinemas.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name} ({c.city})
              </option>
            ))}
          </select>
        </div>

        <div className="form-field">
          <label>Screen *</label>
          <select
            name="screenId"
            value={form.screenId}
            onChange={change}
            required
            disabled={!form.cinemaId}
          >
            <option value="">
              {form.cinemaId && screens.length === 0 ? "No screens with seats" : "Select a screen"}
            </option>
            {screens.map((s) => (
              <option key={s.id} value={s.id}>
                {s.name} ({s.seatCount} seats)
              </option>
            ))}
          </select>
        </div>
      </div>

      <div className="form-row">
        <div className="form-field">
          <label>Start time *</label>
          <input
            name="startTime"
            type="datetime-local"
            value={form.startTime}
            onChange={change}
            required
          />
        </div>
        <div className="form-field">
          <label>Base ticket price (₹) *</label>
          <input
            name="price"
            type="number"
            min="1"
            step="0.01"
            value={form.price}
            onChange={change}
            required
          />
        </div>
      </div>

      <p className="form-hint">
        The end time is calculated automatically (movie length + 15 minutes cleaning).
        Premium seats cost 1.5× the base price.
      </p>

      {error && <p className="form-error">{error}</p>}

      <div className="form-actions">
        <button type="button" className="btn btn-outline btn-sm" onClick={onCancel}>
          Cancel
        </button>
        <button type="submit" className="btn btn-primary btn-sm" disabled={saving}>
          {saving ? "Scheduling..." : "Schedule show"}
        </button>
      </div>
    </form>
  );
}

function AdminShows() {
  const [search, setSearch] = useState("");
  const [upcomingOnly, setUpcomingOnly] = useState(true);
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);
  const [showForm, setShowForm] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);

  const debouncedSearch = useDebounce(search);

  useEffect(() => {
    let cancelled = false;

    getAdminShows({
      search: debouncedSearch || undefined,
      upcomingOnly,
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
        if (!cancelled) setError("Could not load shows.");
      });

    return () => {
      cancelled = true;
    };
  }, [debouncedSearch, upcomingOnly, page, reloadKey]);

  const reload = () => setReloadKey((k) => k + 1);

  const handleDelete = async (show) => {
    if (!window.confirm(`Delete the ${show.movieTitle} show on ${formatDateTime(show.startTime)}?`)) return;
    try {
      await deleteShow(show.id);
      reload();
    } catch (err) {
      window.alert(getErrorMessage(err));
    }
  };

  return (
    <div>
      <div className="admin-header">
        <h1>Showtimes</h1>
        <button className="btn btn-primary btn-sm" onClick={() => setShowForm(true)}>
          + Schedule show
        </button>
      </div>

      <div className="toolbar">
        <input
          type="text"
          placeholder="Search by movie or cinema..."
          value={search}
          onChange={(e) => {
            setSearch(e.target.value);
            setPage(0);
          }}
        />
        <label className="check">
          <input
            type="checkbox"
            checked={upcomingOnly}
            onChange={(e) => {
              setUpcomingOnly(e.target.checked);
              setPage(0);
            }}
          />
          Upcoming only
        </label>
      </div>

      {error && <p className="status error">{error}</p>}
      {!data && !error && <p className="status">Loading...</p>}

      {data && (
        <>
          <div className="table-wrap">
            <table className="admin-table">
              <thead>
                <tr>
                  <th>Movie</th>
                  <th>Cinema</th>
                  <th>Starts</th>
                  <th>Ends</th>
                  <th>Base price</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {data.content.length === 0 ? (
                  <tr>
                    <td colSpan="6" className="status">No shows found.</td>
                  </tr>
                ) : (
                  data.content.map((s) => (
                    <tr key={s.id}>
                      <td>{s.movieTitle}</td>
                      <td>
                        {s.cinemaName}
                        <span className="cell-sub">{s.screenName} • {s.city}</span>
                      </td>
                      <td>{formatDateTime(s.startTime)}</td>
                      <td>{formatDateTime(s.endTime)}</td>
                      <td>₹{Number(s.price).toFixed(2)}</td>
                      <td>
                        <button className="btn btn-danger btn-sm" onClick={() => handleDelete(s)}>
                          Delete
                        </button>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>

          <p className="table-footer">{data.totalElements} show(s) found</p>
          <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />
        </>
      )}

      {showForm && (
        <Modal title="Schedule a show" onClose={() => setShowForm(false)}>
          <ShowForm
            onSaved={() => {
              setShowForm(false);
              setPage(0);
              reload();
            }}
            onCancel={() => setShowForm(false)}
          />
        </Modal>
      )}
    </div>
  );
}

export default AdminShows;