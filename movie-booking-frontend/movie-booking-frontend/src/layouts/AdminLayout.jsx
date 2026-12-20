import { Outlet } from "react-router-dom";
import AdminSidebar from "../components/AdminSidebar";
import "../styles/Admin.css";

function AdminLayout() {
  return (
    <div className="admin-layout">
      <AdminSidebar />
      <section className="admin-content">
        <Outlet />
      </section>
    </div>
  );
}

export default AdminLayout;