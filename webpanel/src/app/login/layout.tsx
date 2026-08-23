import type { Metadata } from 'next';
import { Inter } from 'next/font/google';
import '../globals.css';

const inter = Inter({ subsets: ['latin'] });

export const metadata: Metadata = {
  title: 'Mango | Login',
};

// Login has its own layout (no Navbar/Footer)
export default function LoginLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className={`${inter.className}`}>
      {children}
    </div>
  );
}
