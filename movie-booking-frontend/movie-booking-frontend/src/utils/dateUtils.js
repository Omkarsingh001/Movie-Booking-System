// "2026-11-06" in the user's LOCAL time zone
export function toDateString(date) {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, "0");
  const d = String(date.getDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
}

export function getNextDays(count) {
  return Array.from({ length: count }, (_, i) => {
    const d = new Date();
    d.setDate(d.getDate() + i);
    return d;
  });
}

// "2026-11-06T18:30:00" -> "06:30 PM"
export function formatTime(dateTimeString) {
  return new Date(dateTimeString)
    .toLocaleTimeString("en-IN", { hour: "2-digit", minute: "2-digit", hour12: true })
    .toUpperCase();
}
// "2026-11-14T18:30:00" -> "Sat, 14 Nov 2026"
export function formatShowDate(dateTimeString) {
  return new Date(dateTimeString).toLocaleDateString("en-IN", {
    weekday: "short",
    day: "numeric",
    month: "short",
    year: "numeric",
  });
}
// "2026-11-14T18:30:00" -> "14 Nov 2026, 06:30 PM"
export function formatDateTime(dateTimeString) {
  if (!dateTimeString) return "-";
  return new Date(dateTimeString).toLocaleString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
    hour12: true,
  });
}