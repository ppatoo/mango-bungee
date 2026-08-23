import { NextResponse } from 'next/server';
import { query, TABLE_HISTORY } from '@/lib/db';
import { getIronSession } from 'iron-session';
import { sessionOptions, SessionData } from '@/lib/session';
import { cookies } from 'next/headers';

// Global cache to prevent heavy DB hits on every refresh
let analyticsCache: Record<string, { data: any; timestamp: number }> = {};
const CACHE_TTL = 5 * 60 * 1000; // 5 minutes

export async function GET(req: Request) {
  try {
    const { searchParams } = new URL(req.url);
    const range = searchParams.get('range') || '7d';
    
    // Check Cache first
    const now = Date.now();
    if (analyticsCache[range] && (now - analyticsCache[range].timestamp) < CACHE_TTL) {
      console.log(`[MANGO] Serving analytics for range ${range} from cache.`);
      return NextResponse.json(analyticsCache[range].data);
    }

    const cookieStore = await cookies();
    const session = await getIronSession<SessionData>(cookieStore, sessionOptions);
    if (!session.isLoggedIn) return NextResponse.json({ error: 'Unauthorized' }, { status: 401 });

    // Time Filtering (Optimized for MySQL)
    let timeFilter = "1=1"; 
    if (range === '24h') timeFilter = "last_login >= DATE_SUB(NOW(), INTERVAL 1 DAY)";
    else if (range === '7d') timeFilter = "last_login >= DATE_SUB(NOW(), INTERVAL 7 DAY)";
    else if (range === '30d') timeFilter = "last_login >= DATE_SUB(NOW(), INTERVAL 30 DAY)";
    else if (range === 'all') timeFilter = "1=1";

    // Run queries
    const platformStats = await query<{ platform: string; cnt: number }>(
      `SELECT platform, COUNT(*) as cnt FROM (
        SELECT player_name, 
        CASE WHEN MAX(origin) IS NOT NULL AND MAX(origin) != '' THEN 'Eagler' ELSE 'Java' END as platform
        FROM ${TABLE_HISTORY} WHERE ${timeFilter} GROUP BY player_name
      ) as u GROUP BY platform`
    ).catch(() => []);

    const results = await Promise.all([
      // 1. Client Brands
      query<{ brand: string; cnt: number }>(
        `SELECT brand, COUNT(DISTINCT player_name) as cnt FROM ${TABLE_HISTORY} WHERE ${timeFilter} AND brand IS NOT NULL AND brand != '' GROUP BY brand ORDER BY cnt DESC LIMIT 10`
      ).catch(() => []),

      // 2. Versions
      query<{ version: string; cnt: number }>(
        `SELECT version, COUNT(DISTINCT player_name) as cnt FROM ${TABLE_HISTORY} WHERE ${timeFilter} AND version IS NOT NULL AND version != '' GROUP BY version ORDER BY cnt DESC LIMIT 10`
      ).catch(() => []),

      // 3. Daily Trends
      query<{ day: string; allowed: number; blocked: number }>(
        `SELECT DATE_FORMAT(last_login, '%Y-%m-%d') as day, 
         COUNT(DISTINCT CASE WHEN blocked = 0 THEN player_name END) as allowed, 
         COUNT(DISTINCT CASE WHEN blocked = 1 THEN player_name END) as blocked 
         FROM ${TABLE_HISTORY} WHERE ${timeFilter} GROUP BY day ORDER BY day DESC LIMIT 30`
      ).catch(() => []),

      // 4. Countries
      query<{ country: string; cnt: number }>(
        `SELECT country, COUNT(DISTINCT player_name) as cnt FROM ${TABLE_HISTORY} WHERE ${timeFilter} AND country IS NOT NULL AND country != '' AND country != '??' GROUP BY country`
      ).catch(() => []),

      // 5. RANGE SUMMARY (UNIQUE in RANGE)
      query<{ total: number; eagler: number; java: number }>(
        `SELECT COUNT(*) as total, 
         SUM(CASE WHEN platform = 'Eagler' THEN 1 ELSE 0 END) as eagler, 
         SUM(CASE WHEN platform = 'Java' THEN 1 ELSE 0 END) as java 
         FROM (
          SELECT player_name, CASE WHEN MAX(origin) IS NOT NULL AND MAX(origin) != '' THEN 'Eagler' ELSE 'Java' END as platform
          FROM ${TABLE_HISTORY} WHERE ${timeFilter} GROUP BY player_name
         ) as u`
      ).catch(() => []),

      // 6. RANGE VOLUME (TOTAL in RANGE)
      query<{ cnt: number }>(
        `SELECT COUNT(*) as cnt FROM ${TABLE_HISTORY} WHERE ${timeFilter}`
      ).catch(() => [{ cnt: 0 }])
    ]);

    const [brands, versions, dailyStats, countryStats, summaryRows, rangeVolumeRows] = results;

    const summaryRow = (summaryRows as any)[0] || { total: 0, eagler: 0, java: 0 };
    const rangeVolume = (rangeVolumeRows as any)[0]?.cnt || 0;
    
    const responseData = {
      platforms: platformStats,
      brands,
      versions,
      daily: (dailyStats as any).reverse(),
      countries: (countryStats as any).reduce((acc: any, curr: any) => {
        acc[curr.country] = { count: Number(curr.cnt), percent: 0 };
        return acc;
      }, {}),
      summary: {
        total: Number(rangeVolume),
        unique: Number(summaryRow.total || 0),
        eagler: Number(summaryRow.eagler || 0),
        java: Number(summaryRow.java || 0)
      }
    };

    // Update Cache
    analyticsCache[range] = {
      data: responseData,
      timestamp: Date.now()
    };
    
    return NextResponse.json(responseData);
  } catch (error: any) {
    console.error('[MANGO] Analytics API Fatal Error:', error);
    return NextResponse.json({ error: error.message }, { status: 500 });
  }
}
