import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import {
  getCinema,
  getScreensByCinema,
  createScreen,
  deleteScreen,
  generateSeats,
} from "../../api/adminApi";
import Modal from "../../components/Modal";
import { getErrorMessage } from "../../utils/errorUtils";

function LayoutForm({ screen, onSaved, onCancel }) {
  const [form, setForm] = useState({ rows: 8, seatsPerRow: 12, premiumRows: 2 });
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);

  const change = (e) => setForm({ ...form, [e.target.name]: e.target.value });
  const total = Number(form.rows) * Number(form.seatsPerRow);

  const submit = async (e) => {
    e.preventDefault();
    setError("");
    setSaving(true);
    try {
      await generateSeats(screen.id, {
        rows: Number(form.rows),
        seatsPerRow: Number(form.seatsPerRow),
        premiumRows: Number(form.premiumRows),
      });
      onSaved();
    } catch (err) {
      setError(getErrorMessage(err));
      setSaving(false);
    }
  };

  return (
    <form onSubmit={submit}>
      <p className="form-hint">
        Rows are lettered A, B, C... The last rows (at the back) become premium seats.
      </p>

      <div className="form-row">
        <div className="form-field">
          <label>Rows (1 to 26)</label>
          <input name="rows" type="number" min="1" max="26" value={form.rows} onChange={change} required />
        </div>
        <div className="form-field">
          <label>Seats per row (1 to 30)</label>
          <input name="seatsPerRow" type="number" min="1" max="30" value={form.seatsPerRow} onChange={change} required />
        </div>
      </div>

      <div className="form-field">
        <label>Premium rows (at the back)</label>
        <input name="premiumRows" type="number" min="0" value={form.premiumRows} onChange={change} required />
      </div>

      <p className="form-hint">This will create <strong>{total || 0}</strong> seats.</p>

      {error && <p className="form-error">{error}</p>}

      <div className="form-actions">
        <button type="button" className="btn btn-outline btn-sm" onClick={onCancel}>
          Cancel
        </button>
        <button type="submit" className="btn btn-primary btn-sm" disabled={saving}>
          {saving ? "Generating..." : "Generate seats"}
        </button>
      </div>
    </form>
  );
}

function AdminScreens() {
  const { cinemaId } = useParams();

  const [cinema, setCinema] = useState(null);
  const [screens, setScreens] = useState([]);
  const [name, setName] = useState("");
  const [formError, setFormError] = useState("");
  const [layoutFor, setLayoutFor] = useState(null);
  const [error, setError] = useState(null);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    Promise.all([getCinema(cinemaId), getScreensByCinema(cinemaId)])
      .then(([cinemaRes, screensRes]) => {
        setCinema(cinemaRes.data);
        setScreens(screensRes.data);
      })
      .catch(() => setError("Could not load this cinema."));
  }, [cinemaId, reloadKey]);

  const reload = () => setReloadKey((k) => k + 1);

  const handleAdd = async (e) => {
    e.preventDefault();
    setFormError("");
    try {
      await createScreen(cinemaId, { name });
      setName("");
      reload();
    } catch (err) {
      setFormError(getErrorMessage(err));
    }
  };

  const handleDelete = async (screen) => {
    if (!window.confirm(`Delete "${screen.name}" and its ${screen.seatCount} seats?`)) return;
    try {
      await deleteScreen(screen.id);
      reload();
    } catch (err) {
      window.alert(getErrorMessage(err));
    }
  };

  if (error) return <p className="status error">{error}</p>;
  if (!cinema) return <p className="status">Loading...</p>;

  return (
    <div>
      <Link to="/admin/cinemas" className="back-link">← Back to cinemas</Link>

      <div className="admin-header">
        <h1>{cinema.name} <span className="muted">• {cinema.city}</span></h1>
      </div>

      <form className="inline-form" onSubmit={handleAdd}>
        <input
          placeholder="New screen name, e.g. Screen 1"
          value={name}
          onChange={(e) => setName(e.target.value)}
          required
        />
        <button className="btn btn-primary btn-sm" type="submit">+ Add screen</button>
      </form>
      {formError && <p className="form-error">{formError}</p>}

      <div className="table-wrap">
        <table className="admin-table">
          <thead>
            <tr>
              <th>Screen</th>
              <th>Seats</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {screens.length === 0 ? (
              <tr>
                <td colSpan="3" className="status">No screens yet. Add one above.</td>
              </tr>
            ) : (
              screens.map((s) => (
                <tr key={s.id}>
                  <td>{s.name}</td>
                  <td>{s.seatCount > 0 ? `${s.seatCount} seats` : "No seats yet"}</td>
                  <td>
                    <div className="row-actions">
                      {s.seatCount === 0 && (
                        <button className="btn btn-primary btn-sm" onClick={() => setLayoutFor(s)}>
                          Generate seats
                        </button>
                      )}
                      <button className="btn btn-danger btn-sm" onClick={() => handleDelete(s)}>
                        Delete
                      </button>
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {layoutFor && (
        <Modal title={`Seat layout for ${layoutFor.name}`} onClose={() => setLayoutFor(null)}>
          <LayoutForm
            screen={layoutFor}
            onSaved={() => {
              setLayoutFor(null);
              reload();
            }}
            onCancel={() => setLayoutFor(null)}
          />
        </Modal>
      )}
    </div>
  );
}

export default AdminScreens;