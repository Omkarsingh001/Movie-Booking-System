import { Link } from "react-router-dom";

function NotFound() {
  return (
    <div className="page-message">
      <h1>404</h1>
      <p>We couldn't find the page you were looking for.</p>
      <Link to="/" className="btn btn-primary">Back to movies</Link>
    </div>
  );
}

export default NotFound;