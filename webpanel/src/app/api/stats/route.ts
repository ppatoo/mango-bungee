import { NextResponse } from 'next/server';
import { query, TABLE_HISTORY } from '@/lib/db';
import { getLiveStats } from '@/lib/mango-api';
import { getIronSession } from 'iron-session';
import { sessionOptions, SessionData } from '@/lib/session';
import { cookies } from 'next/headers';

export async function GET() {
  const cookieStore = await cookies();
  const session = await getIronSession<SessionData>(cookieStore, sessionOptions);
  if (!session.isLoggedIn) {
    return NextResponse.json({ error: 'Unauthorized' }, { status: 401 });
  }

  // Basic totals
  const [totalRow] = await query<{ total: number }>(
    `SELECT COUNT(DISTINCT player_name) AS total FROM ${TABLE_HISTORY}`
  );
  const [blockedRow] = await query<{ total: number }>(
    `SELECT COUNT(*) AS total FROM ${TABLE_HISTORY} WHERE blocked = 1`
  );
  const [allowedRow] = await query<{ total: number }>(
    `SELECT COUNT(*) AS total FROM ${TABLE_HISTORY} WHERE blocked = 0`
  );

  // Eagler vs Java detection
  // If origin is NOT NULL and NOT empty, it's Eagler. Otherwise Java.
  const [eaglerRow] = await query<{ cnt: number }>(
    `SELECT COUNT(*) AS cnt FROM ${TABLE_HISTORY} WHERE blocked = 0 AND origin IS NOT NULL AND origin != ''`
  );
  const totalAllowed = allowedRow?.total || 0;
  const eaglerCount = eaglerRow?.cnt || 0;
  const javaCount = Math.max(0, totalAllowed - eaglerCount);

  // Brand popularity
  const brandRows = await query<{ brand: string; cnt: number }>(
    `SELECT brand, COUNT(*) AS cnt FROM ${TABLE_HISTORY} WHERE blocked = 0 AND brand IS NOT NULL GROUP BY brand ORDER BY cnt DESC LIMIT 10`
  );

  // Country distribution
  const countryRows = await query<{ country: string; cnt: number }>(
    `SELECT country, COUNT(*) AS cnt FROM ${TABLE_HISTORY} WHERE blocked = 0 AND country IS NOT NULL AND country != '??' GROUP BY country ORDER BY cnt DESC LIMIT 100`
  );
  const countries: Record<string, number> = {};
  countryRows.forEach((r) => { countries[r.country] = r.cnt; });

  // Recent blocks
  const recentBlocked = await query<{
    player_name: string;
    brand: string;
    origin: string;
    last_login: string;
    block_reason: string;
  }>(
    `SELECT player_name, brand, origin, last_login, block_reason FROM ${TABLE_HISTORY} WHERE blocked = 1 ORDER BY id DESC LIMIT 10`
  );

  const liveStats = await getLiveStats();

  const totalPlayers = totalRow?.total || 0;
  const totalBlocked = blockedRow?.total || 0;
  const total = totalBlocked + totalAllowed;
  const blockRate = total > 0 ? ((totalBlocked / total) * 100).toFixed(1) : '0.0';

  return NextResponse.json({
    totalPlayers,
    totalBlocked,
    totalAllowed,
    blockRate,
    platforms: {
      eagler: eaglerCount,
      java: javaCount
    },
    brandPopularity: brandRows,
    countries,
    recentBlocked,
    liveOnline: liveStats?.total_players ?? 0,
    liveBrands: liveStats?.brand_popularity ?? null,
  });
}
