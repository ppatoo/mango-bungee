import { NextRequest, NextResponse } from 'next/server';
import { getIronSession } from 'iron-session';
import { sessionOptions, SessionData } from '@/lib/session';
import { cookies } from 'next/headers';

export async function POST(req: NextRequest) {
  const cookieStore = await cookies();
  const session = await getIronSession<SessionData>(cookieStore, sessionOptions);
  if (!session.isLoggedIn) return NextResponse.json({ error: 'Unauthorized' }, { status: 401 });

  const { type, value } = await req.json();
  const validTypes = ['brand', 'link', 'word'];
  if (!validTypes.includes(type) || !value) {
    return NextResponse.json({ error: 'Invalid type or value' }, { status: 400 });
  }

  const apiUrl = process.env.MANGO_API_URL;
  const apiToken = process.env.MANGO_API_TOKEN;

  if (!apiUrl || !apiToken) {
    return NextResponse.json({ error: 'Mango API not configured' }, { status: 503 });
  }

  // The Mango plugin does not yet expose a REST route for adding blocked values.
  // This hits the in-game /mango add command via the plugin's future API extension.
  // For now we return a descriptive message.
  return NextResponse.json({
    ok: false,
    message: `To block this ${type}, run in-game: /mango add ${type} ${value}`,
  });
}
