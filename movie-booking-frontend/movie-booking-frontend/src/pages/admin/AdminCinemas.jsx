import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { getAllCinemas } from "../../api/cinemaApi";
import { createCinema, updateCinema, deleteCinema } from "../../api/adminApi";
import Modal from "../../components/Modal";
import { getErrorMessage } from "../../utils/errorUtils";

function CinemaForm({ cinema, onSaved, onCancel }) {
  const [form, setForm] = useState({
    name: cinema?.name || "",
    city: cinema?.city || "",
    address: cinema?.address || "",
  });
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);

  const change = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setError("");
    setSaving(true);

    const payload = { ...form, address: form.address || null };

    try {
      if (cinema) {
        await updateCinema(cinema.id, payload);
      } else {
        await createCinema(payload);
      }
      onSaved();
    } catch (err) {
      setError(getErrorMessage(err));
      setSaving(false);
    }
  };

  return (
    <form onSubmit={submit}>
      <div className="form-field">
        <label>Cinema name *</label>
        <input name="name" value={form.name} onChange={change} required />
      </div>
      <div className="form-field">
        <label>City *</label>
        <input name="city" value={form.city} onChange={change} required />
      </div>
      <div className="form-field">
        <label>Address</label>
        <input name="address" value={form.address} onChange={change} />
      </div>

      {error && <p className="form-error">{error}</p>}

      <div className="form-actions">
        <button type="button" className="btn btn-outline btn-sm" onClick={onCancel}>
          Cancel
        </button>
        <button type="submit" className="btn btn-primary btn-sm" disabled={saving}>
          {saving ? "Saving..." : "Save cinema"}
        </button>
      </div>
    </form>
  );
}

function AdminCinemas() {
  const [cinemas, setCinemas] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [editing, setEditing] = useState(null);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    getAllCinemas()
      .then((res) => setCinemas(res.data))
      .catch(() => setError("Could not load cinemas."))
      .finally(() => setLoading(false));
  }, [reloadKey]);

  const reload = () => setReloadKey((k) => k + 1);

  const handleDelete = async (cinema) => {
    if (!window.confirm(`Delete "${cinema.name}" and all its screens and seats?`)) return;
    try {
      await deleteCinema(cinema.id);
      reload();
    } catch (err) {
      window.alert(getErrorMessage(err));
    }
  };

  if (loading) return <p className="status">Loading...</p>;
  if (error) return <p className="status error">{error}</p>;

  return (
    <div>
      <div className="admin-header">
        <h1>Cinemas</h1>
        <button className="btn btn-primary btn-sm" onClick={() => setEditing({})}>
          + Add cinema
        </button>
      </div>

      <div className="table-wrap">
        <table className="admin-table">
          <thead>
            <tr>
              <th>Name</th>
              <th>City</th>
              <th>Address</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {cinemas.length === 0 ? (
              <tr>
                <td colSpan="4" className="status">No cinemas yet.</td>
              </tr>
            ) : (
              cinemas.map((c) => (
                <tr key={c.id}>
                  <td>{c.name}</td>
                  <td>{c.city}</td>
                  <td>{c.address || "-"}</td>
                  <td>
                    <div className="row-actions">
                      <Link to={`/admin/cinemas/${c.id}/screens`} className="btn btn-primary btn-sm">
                        Screens
                      </Link>
                      <button className="btn btn-outline btn-sm" onClick={() => setEditing(c)}>
                        Edit
                      </button>
                      <button className="btn btn-danger btn-sm" onClick={() => handleDelete(c)}>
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

      {editing && (
        <Modal title={editing.id ? "Edit cinema" : "Add cinema"} onClose={() => setEditing(null)}>
          <CinemaForm
            cinema={editing.id ? editing : null}
            onSaved={() => {
              setEditing(null);
              reload();
            }}
            onCancel={() => setEditing(null)}
          />
        </Modal>
      )}
    </div>
  );
}

export default AdminCinemas;