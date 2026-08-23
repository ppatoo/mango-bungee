import { NextResponse } from 'next/server';
import { query, TABLE_HISTORY } from '@/lib/db';
import { getIronSession } from 'iron-session';
import { sessionOptions, SessionData } from '@/lib/session';
import { cookies } from 'next/headers';

export async function GET(req: Request) {
  const { searchParams } = new URL(req.url);
  const page = parseInt(searchParams.get('page') || '1');
  const limit = 50;
  const offset = (page - 1) * limit;

  const cookieStore = await cookies();
  const session = await getIronSession<SessionData>(cookieStore, sessionOptions);
  if (!session.isLoggedIn) return NextResponse.json({ error: 'Unauthorized' }, { status: 401 });

  // Get ACTUAL total unique origins count
  const [totalCountRow] = await query<{ totalUnique: number }>(
    `SELECT COUNT(DISTINCT origin) AS totalUnique FROM ${TABLE_HISTORY} WHERE origin IS NOT NULL AND origin != ''`
  );

  // Get the MOST BLOCKED origin
  const [mostBlockedRow] = await query<{ origin: string; cnt: number }>(
    `SELECT origin, COUNT(*) AS cnt 
     FROM ${TABLE_HISTORY} 
     WHERE blocked = 1 AND origin IS NOT NULL AND origin != ''
     GROUP BY origin 
     ORDER BY cnt DESC 
     LIMIT 1`
  );

  // Get paginated origins
  const origins = await query<{
    origin: string;
    total: number;
    blocked: number;
  }>(
    `SELECT origin, 
      COUNT(*) AS total, 
      SUM(CASE WHEN blocked = 1 THEN 1 ELSE 0 END) AS blocked
    FROM ${TABLE_HISTORY}
    WHERE origin IS NOT NULL AND origin != ''
    GROUP BY origin 
    ORDER BY total DESC 
    LIMIT ? OFFSET ?`,
    [limit, offset]
  );

  // Recent players per origin (only for the current page's origins)
  const topOrigins = origins.slice(0, 5).map((o) => o.origin);
  const recentByOrigin: Record<string, { player_name: string; blocked: number }[]> = {};
  
  for (const origin of topOrigins) {
    const rows = await query<{ player_name: string; blocked: number }>(
      `SELECT player_name, blocked FROM ${TABLE_HISTORY} WHERE origin = ? ORDER BY id DESC LIMIT 5`,
      [origin]
    );
    recentByOrigin[origin] = rows;
  }

  const result = origins.map((o) => ({
    origin: o.origin,
    total: Number(o.total),
    blocked: Number(o.blocked),
    allowed: Number(o.total) - Number(o.blocked),
    allowRate: o.total > 0 ? (((Number(o.total) - Number(o.blocked)) / Number(o.total)) * 100).toFixed(1) : '100.0',
    recentPlayers: recentByOrigin[o.origin] || [],
  }));

  return NextResponse.json({ 
    origins: result,
    totalUnique: totalCountRow?.totalUnique || 0,
    mostBlocked: mostBlockedRow || { origin: 'None', cnt: 0 },
    page,
    totalPages: Math.ceil((totalCountRow?.totalUnique || 0) / limit)
  });
}
