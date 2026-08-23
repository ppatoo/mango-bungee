import type { Metadata } from 'next';
import { Inter, Outfit } from 'next/font/google';
import './globals.css';
import ClientLayout from '@/components/ClientLayout';

const inter = Inter({ subsets: ['latin'], variable: '--font-inter' });
const outfit = Outfit({ subsets: ['latin'], variable: '--font-outfit' });

export const metadata: Metadata = {
  title: 'Mango | Network Protection Dashboard',
  description: 'Real-time Eaglercraft server protection dashboard — track player brands, block attempts, and origins.',
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en" className={`${inter.variable} ${outfit.variable}`}>
      <body className="font-sans min-h-screen bg-[#111111] text-[#eee] selection:bg-[#F5C518]/30">
        <ClientLayout>
          {children}
        </ClientLayout>
      </body>
    </html>
  );
}
