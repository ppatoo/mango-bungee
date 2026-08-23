import { NextRequest, NextResponse } from 'next/server';
import { query, TABLE_HISTORY } from '@/lib/db';
import { getIronSession } from 'iron-session';
import { sessionOptions, SessionData } from '@/lib/session';
import { cookies } from 'next/headers';

export async function GET(req: NextRequest) {
  const cookieStore = await cookies();
  const session = await getIronSession<SessionData>(cookieStore, sessionOptions);
  if (!session.isLoggedIn) return NextResponse.json({ error: 'Unauthorized' }, { status: 401 });

  const { searchParams } = new URL(req.url);
  const player = searchParams.get('player') || '';
  const page = Math.max(1, parseInt(searchParams.get('page') || '1'));
  const pageSize = 10;
  const offset = (page - 1) * pageSize;

  if (!player.trim()) {
    return NextResponse.json({ error: 'Missing player param' }, { status: 400 });
  }

  const rows = await query<{
    brand: string;
    version: string;
    origin: string;
    last_login: string;
    blocked: number;
    block_reason: string;
  }>(
    `SELECT brand, version, origin, last_login, blocked, block_reason FROM ${TABLE_HISTORY} WHERE player_name = ? ORDER BY id DESC LIMIT ? OFFSET ?`,
    [player.toLowerCase(), pageSize, offset]
  );

  const [countRow] = await query<{ total: number }>(
    `SELECT COUNT(*) AS total FROM ${TABLE_HISTORY} WHERE player_name = ?`,
    [player.toLowerCase()]
  );

  const [blockedCount] = await query<{ total: number }>(
    `SELECT COUNT(*) AS total FROM ${TABLE_HISTORY} WHERE player_name = ? AND blocked = 1`,
    [player.toLowerCase()]
  );

  const [mostUsed] = await query<{ brand: string }>(
    `SELECT brand FROM ${TABLE_HISTORY} WHERE player_name = ? AND blocked = 0 AND brand IS NOT NULL GROUP BY brand ORDER BY COUNT(*) DESC LIMIT 1`,
    [player.toLowerCase()]
  );

  const total = countRow?.total || 0;
  const totalPages = Math.max(1, Math.ceil(total / pageSize));

  return NextResponse.json({
    player,
    history: rows.map((r) => ({ ...r, blocked: r.blocked === 1 })),
    totalEntries: total,
    totalBlocked: blockedCount?.total || 0,
    mostUsedBrand: mostUsed?.brand || 'Unknown',
    page,
    totalPages,
  });
}
