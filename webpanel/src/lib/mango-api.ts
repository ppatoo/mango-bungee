const BASE = process.env.MANGO_API_URL || 'http://localhost:8080';
const TOKEN = process.env.MANGO_API_TOKEN || '';

async function mangoFetch(path: string) {
  try {
    const res = await fetch(`${BASE}${path}`, {
      headers: { Authorization: `Bearer ${TOKEN}` },
      // Short timeout so dashboard still loads if plugin is offline
      signal: AbortSignal.timeout(4000),
    });
    if (!res.ok) return null;
    return res.json();
  } catch {
    return null;
  }
}

export async function getLiveStats() {
  return mangoFetch('/api/stats');
}

export async function getLivePlayerHistory(player: string) {
  return mangoFetch(`/api/history/${player}`);
}
