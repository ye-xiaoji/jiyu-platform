export function safeMediaUrl(value: string | null | undefined): string | null {
  if (!value) return null;
  if (value.startsWith("/") || value.startsWith("data:image/") || value.startsWith("blob:")) {
    return value;
  }
  try {
    const parsed = new URL(value, window.location.origin);
    if (parsed.origin !== window.location.origin) return null;
    if (!parsed.pathname.startsWith("/media/") && !parsed.pathname.startsWith("/api/media/")) {
      return null;
    }
    return parsed.href;
  } catch {
    return null;
  }
}
