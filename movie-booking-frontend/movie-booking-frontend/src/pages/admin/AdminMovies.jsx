import { useEffect, useState } from "react";
import { getAllMovies } from "../../api/movieApi";
import { createMovie, updateMovie, deleteMovie } from "../../api/adminApi";
import Modal from "../../components/Modal";
import { getErrorMessage } from "../../utils/errorUtils";

const EMPTY_FORM = {
  title: "",
  description: "",
  genre: "",
  language: "",
  durationMinutes: "",
  releaseDate: "",
  posterUrl: "",
};

function MovieForm({ movie, onSaved, onCancel }) {
  const [form, setForm] = useState(
    movie
      ? {
          title: movie.title,
          description: movie.description || "",
          genre: movie.genre,
          language: movie.language,
          durationMinutes: movie.durationMinutes,
          releaseDate: movie.releaseDate || "",
          posterUrl: movie.posterUrl || "",
        }
      : EMPTY_FORM
  );
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);

  const change = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setError("");
    setSaving(true);

    const payload = {
      ...form,
      durationMinutes: Number(form.durationMinutes),
      description: form.description || null,
      releaseDate: form.releaseDate || null,
      posterUrl: form.posterUrl || null,
    };

    try {
      if (movie) {
        await updateMovie(movie.id, payload);
      } else {
        await createMovie(payload);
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
        <label>Title *</label>
        <input name="title" value={form.title} onChange={change} required />
      </div>

      <div className="form-field">
        <label>Description</label>
        <textarea name="description" rows="3" value={form.description} onChange={change} />
      </div>

      <div className="form-row">
        <div className="form-field">
          <label>Genre *</label>
          <input name="genre" value={form.genre} onChange={change} required />
        </div>
        <div className="form-field">
          <label>Language *</label>
          <input name="language" value={form.language} onChange={change} required />
        </div>
      </div>

      <div className="form-row">
        <div className="form-field">
          <label>Duration (minutes) *</label>
          <input
            name="durationMinutes"
            type="number"
            min="1"
            value={form.durationMinutes}
            onChange={change}
            required
          />
        </div>
        <div className="form-field">
          <label>Release date</label>
          <input name="releaseDate" type="date" value={form.releaseDate} onChange={change} />
        </div>
      </div>

      <div className="form-field">
        <label>Poster URL</label>
        <input
          name="posterUrl"
          value={form.posterUrl}
          onChange={change}
          placeholder="/posters/inception.jpg or https://..."
        />
      </div>

      {error && <p className="form-error">{error}</p>}

      <div className="form-actions">
        <button type="button" className="btn btn-outline btn-sm" onClick={onCancel}>
          Cancel
        </button>
        <button type="submit" className="btn btn-primary btn-sm" disabled={saving}>
          {saving ? "Saving..." : "Save movie"}
        </button>
      </div>
    </form>
  );
}

function AdminMovies() {
  const [movies, setMovies] = useState([]);
  const [search, setSearch] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [editing, setEditing] = useState(null);   // null = closed, {} = new, movie = edit
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    getAllMovies()
      .then((res) => setMovies(res.data))
      .catch(() => setError("Could not load movies."))
      .finally(() => setLoading(false));
  }, [reloadKey]);

  const reload = () => setReloadKey((k) => k + 1);

  const handleDelete = async (movie) => {
    if (!window.confirm(`Delete "${movie.title}"?`)) return;
    try {
      await deleteMovie(movie.id);
      reload();
    } catch (err) {
      window.alert(getErrorMessage(err));
    }
  };

  const visible = movies.filter((m) =>
    m.title.toLowerCase().includes(search.toLowerCase())
  );

  if (loading) return <p className="status">Loading...</p>;
  if (error) return <p className="status error">{error}</p>;

  return (
    <div>
      <div className="admin-header">
        <h1>Movies</h1>
        <button className="btn btn-primary btn-sm" onClick={() => setEditing({})}>
          + Add movie
        </button>
      </div>

      <div className="toolbar">
        <input
          type="text"
          placeholder="Search movies..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      </div>

      <div className="table-wrap">
        <table className="admin-table">
          <thead>
            <tr>
              <th></th>
              <th>Title</th>
              <th>Genre</th>
              <th>Language</th>
              <th>Duration</th>
              <th>Release</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {visible.length === 0 ? (
              <tr>
                <td colSpan="7" className="status">No movies found.</td>
              </tr>
            ) : (
              visible.map((m) => (
                <tr key={m.id}>
                  <td>
                    <img
                      className="thumb"
                      src={m.posterUrl || "/posters/placeholder.svg"}
                      alt=""
                      onError={(e) => {
                        e.target.onerror = null;
                        e.target.src = "/posters/placeholder.svg";
                      }}
                    />
                  </td>
                  <td>{m.title}</td>
                  <td>{m.genre}</td>
                  <td>{m.language}</td>
                  <td>{m.durationMinutes} min</td>
                  <td>{m.releaseDate || "-"}</td>
                  <td>
                    <div className="row-actions">
                      <button className="btn btn-outline btn-sm" onClick={() => setEditing(m)}>
                        Edit
                      </button>
                      <button className="btn btn-danger btn-sm" onClick={() => handleDelete(m)}>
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
        <Modal title={editing.id ? "Edit movie" : "Add movie"} onClose={() => setEditing(null)}>
          <MovieForm
            movie={editing.id ? editing : null}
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

export default AdminMovies;