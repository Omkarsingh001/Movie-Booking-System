import { NavLink } from "react-router-dom";

const LINKS = [
  { to: "/admin", label: "📊 Dashboard", end: true },
  { to: "/admin/movies", label: "🎬 Movies" },
  { to: "/admin/cinemas", label: "🏛 Cinemas & Screens" },
  { to: "/admin/shows", label: "🕒 Showtimes" },
  { to: "/admin/bookings", label: "🎟 Bookings" },
  { to: "/admin/payments", label: "💳 Payments" },
];

function AdminSidebar() {
  return (
    <aside className="admin-sidebar">
      <h3>Admin</h3>
      {LINKS.map((link) => (
        <NavLink key={link.to} to={link.to} end={link.end}>
          {link.label}
        </NavLink>
      ))}
    </aside>
  );
}

export default AdminSidebar;