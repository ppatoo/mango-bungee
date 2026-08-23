import { NextResponse } from 'next/server';
import type { NextRequest } from 'next/server';
import { getIronSession } from 'iron-session';
import { cookies } from 'next/headers';
import { sessionOptions, SessionData } from './lib/session';

export async function middleware(req: NextRequest) {
  const res = NextResponse.next();
  const session = await getIronSession<SessionData>(await cookies(), sessionOptions);

  const { pathname } = req.nextUrl;

  // 1. If trying to access dashboard but NOT logged in -> Redirect to /login
  if (!session.isLoggedIn && !pathname.startsWith('/login') && !pathname.startsWith('/api/auth') && !pathname.startsWith('/_next')) {
    const url = req.nextUrl.clone();
    url.pathname = '/login';
    url.search = ''; // Clear search params to prevent carrying over loops
    return NextResponse.redirect(url);
  }

  // 2. If logged in but trying to access /login -> Redirect to /
  if (session.isLoggedIn && pathname.startsWith('/login')) {
    const url = req.nextUrl.clone();
    url.pathname = '/';
    return NextResponse.redirect(url);
  }

  return res;
}

export const config = {
  matcher: ['/((?!api|_next/static|_next/image|favicon.ico).*)'],
};
