import { Component } from "react";

class ErrorBoundary extends Component {
  state = { hasError: false };

  static getDerivedStateFromError() {
    return { hasError: true };
  }

  componentDidCatch(error, info) {
    console.error("UI error:", error, info);
  }

  render() {
    if (this.state.hasError) {
      return (
        <div className="page-message">
          <h1>Something went wrong</h1>
          <p>An unexpected error occurred. Please try again.</p>
          <button className="btn btn-primary" onClick={() => window.location.assign("/")}>
            Back to home
          </button>
        </div>
      );
    }
    return this.props.children;
  }
}

export default ErrorBoundary;