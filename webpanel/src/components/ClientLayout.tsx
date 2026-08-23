'use client';

import { usePathname } from 'next/navigation';
import Navbar from '@/components/Navbar';
import Footer from '@/components/Footer';

export default function ClientLayout({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const isLoginPage = pathname === '/login';

  return (
    <>
      {!isLoginPage && <Navbar />}
      <main className={!isLoginPage ? "min-h-[calc(100vh-140px)]" : ""}>
        {children}
      </main>
      {!isLoginPage && <Footer />}
    </>
  );
}
