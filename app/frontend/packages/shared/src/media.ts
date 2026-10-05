/** Keep rendered media on the current origin while allowing local upload previews. */
export function safeMediaUrl(value: string | null | undefined): string | null {
  if (!value) return null;

  if (
    value.startsWith("/") ||
    value.startsWith("data:image/") ||
    value.startsWith("blob:")
  ) {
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

/** Normalize only server-owned media paths for persistence and API writes. */
export function safeServerMediaUrl(value: string | null | undefined): string | null {
  if (!value) return null;

  const safe = safeMediaUrl(value.trim());
  if (!safe || safe.startsWith("data:") || safe.startsWith("blob:")) return null;

  try {
    const parsed = new URL(safe, window.location.origin);
    if (parsed.origin !== window.location.origin) return null;
    if (!parsed.pathname.startsWith("/media/") && !parsed.pathname.startsWith("/api/media/")) {
      return null;
    }
    return `${parsed.pathname}${parsed.search}`;
  } catch {
    return null;
  }
}
