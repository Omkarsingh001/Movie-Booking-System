export function getErrorMessage(err, fallback = "Something went wrong. Please try again.") {
  if (!err.response) return "Cannot reach the server.";
  const data = err.response.data;
  if (data?.errors) return Object.values(data.errors).join(" ");
  if (data?.error) return data.error;
  return fallback;
}