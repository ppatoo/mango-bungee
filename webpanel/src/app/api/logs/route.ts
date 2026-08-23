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
  const page = Math.max(1, parseInt(searchParams.get('page') || '1'));
  const pageSize = 15;
  const offset = (page - 1) * pageSize;

  const playerFilter = searchParams.get('player') || '';
  const brandFilter = searchParams.get('brand') || '';
  const originFilter = searchParams.get('origin') || '';
  const dateFilter = searchParams.get('date') || '';

  const conditions: string[] = ['blocked = 1'];
  const params: unknown[] = [];

  if (playerFilter) { conditions.push('player_name LIKE ?'); params.push(`%${playerFilter}%`); }
  if (brandFilter) { conditions.push('brand LIKE ?'); params.push(`%${brandFilter}%`); }
  if (originFilter) { conditions.push('origin LIKE ?'); params.push(`%${originFilter}%`); }
  if (dateFilter) { conditions.push('last_login LIKE ?'); params.push(`%${dateFilter}%`); }

  const where = 'WHERE ' + conditions.join(' AND ');

  const rows = await query<{
    id: number;
    player_name: string;
    brand: string;
    version: string;
    origin: string;
    last_login: string;
    block_reason: string;
  }>(
    `SELECT id, player_name, brand, version, origin, last_login, block_reason FROM ${TABLE_HISTORY} ${where} ORDER BY id DESC LIMIT ? OFFSET ?`,
    [...params, pageSize, offset]
  );

  const [countRow] = await query<{ total: number }>(
    `SELECT COUNT(*) AS total FROM ${TABLE_HISTORY} ${where}`,
    params
  );

  const total = countRow?.total || 0;
  const totalPages = Math.max(1, Math.ceil(total / pageSize));

  return NextResponse.json({ logs: rows, total, page, totalPages });
}
