import { NextResponse } from 'next/server';
import { query, TABLE_HISTORY } from '@/lib/db';
import { getIronSession } from 'iron-session';
import { sessionOptions, SessionData } from '@/lib/session';
import { cookies } from 'next/headers';

export async function GET() {
  const cookieStore = await cookies();
  const session = await getIronSession<SessionData>(cookieStore, sessionOptions);
  if (!session.isLoggedIn) return NextResponse.json({ error: 'Unauthorized' }, { status: 401 });

  // Daily Active Users — unique players seen in last 24 hours (by last_login)
  const [dauRow] = await query<{ cnt: number }>(
    `SELECT COUNT(DISTINCT player_name) AS cnt FROM ${TABLE_HISTORY} WHERE blocked = 0 AND last_login >= DATE_FORMAT(NOW() - INTERVAL 1 DAY, '%m/%d/%y')`
  );

  // Weekly Active Users — unique players seen in last 7 days
  const [wauRow] = await query<{ cnt: number }>(
    `SELECT COUNT(DISTINCT player_name) AS cnt FROM ${TABLE_HISTORY} WHERE blocked = 0 AND last_login >= DATE_FORMAT(NOW() - INTERVAL 7 DAY, '%m/%d/%y')`
  );

  // New players this week — players whose first_join is within last 7 days
  const [newRow] = await query<{ cnt: number }>(
    `SELECT COUNT(DISTINCT player_name) AS cnt FROM ${TABLE_HISTORY} WHERE blocked = 0 AND first_join IS NOT NULL AND first_join >= DATE_FORMAT(NOW() - INTERVAL 7 DAY, '%m/%d/%y')`
  );

  // Returning players — seen in last 7 days but joined before that
  const [returnRow] = await query<{ cnt: number }>(
    `SELECT COUNT(DISTINCT player_name) AS cnt FROM ${TABLE_HISTORY} WHERE blocked = 0 AND last_login >= DATE_FORMAT(NOW() - INTERVAL 7 DAY, '%m/%d/%y') AND (first_join IS NULL OR first_join < DATE_FORMAT(NOW() - INTERVAL 7 DAY, '%m/%d/%y'))`
  );

  // Churned — played 8-30 days ago but not in last 7 days
  const [churnRow] = await query<{ cnt: number }>(
    `SELECT COUNT(DISTINCT player_name) AS cnt FROM ${TABLE_HISTORY} WHERE blocked = 0 AND last_login < DATE_FORMAT(NOW() - INTERVAL 7 DAY, '%m/%d/%y') AND last_login >= DATE_FORMAT(NOW() - INTERVAL 30 DAY, '%m/%d/%y')`
  );

  return NextResponse.json({
    dau: dauRow?.cnt || 0,
    wau: wauRow?.cnt || 0,
    new_players: newRow?.cnt || 0,
    returning_players: returnRow?.cnt || 0,
    churned_count: churnRow?.cnt || 0,
  });
}
