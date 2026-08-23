import { SessionOptions } from 'iron-session';

export interface SessionData {
  isLoggedIn: boolean;
}

export const sessionOptions: SessionOptions = {
  // Use SESSION_SECRET from .env, or a secure 32-char fallback to prevent startup crashes
  password: process.env.SESSION_SECRET || 'CHANGE_ME_TO_A_SECURE_32_CHARACTER_SECRET',
  cookieName: 'mango_session',
  cookieOptions: {
    // Set to false to allow login on HTTP/Direct IP. 
    // If your client uses HTTPS/SSL, they can set this to true.
    secure: false, 
    maxAge: 60 * 60 * 24, // 24 hours
  },
};