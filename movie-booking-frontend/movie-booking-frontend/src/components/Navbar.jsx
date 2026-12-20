import { Link, NavLink, useNavigate } from "react-router-dom";
import { useAuth } from "../hooks/useAuth";
import "../styles/Navbar.css";

function Navbar() {
  const { user, isAdmin, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate("/");
  };

  return (
    <nav className="navbar">
      <Link to="/" className="navbar-logo">
        🎬 Cine<span>Book</span>
      </Link>

      <div className="navbar-links">
        <NavLink to="/" end>Movies</NavLink>
        {user && <NavLink to="/bookings" end>My Bookings</NavLink>}
        {isAdmin && <NavLink to="/admin">Admin</NavLink>}

        {user ? (
          <>
            <span className="navbar-user">Hi, {user.fullName.split(" ")[0]}</span>
            <button className="btn btn-outline btn-sm" onClick={handleLogout}>
              Logout
            </button>
          </>
        ) : (
          <>
            <Link to="/login" className="btn btn-outline btn-sm">Login</Link>
            <Link to="/register" className="btn btn-primary btn-sm">Sign up</Link>
          </>
        )}
      </div>
    </nav>
  );
}

export default Navbar;