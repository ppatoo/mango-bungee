'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { Bell, User } from 'lucide-react';
import MangoIcon from './MangoIcon';

export default function Navbar() {
  const pathname = usePathname();

  const navLinks = [
    { name: 'Overview', href: '/' },
    { name: 'Analytics', href: '/analytics' },
    { name: 'Logs', href: '/logs' },
    { name: 'Lookup', href: '/lookup' },
    { name: 'Origins', href: '/origins' },
  ];

  return (
    <nav className="sticky top-0 z-50 bg-mango-bg/80 backdrop-blur-md border-b border-white/5 px-6 py-4">
      <div className="max-w-7xl mx-auto flex items-center justify-between">
        <Link href="/" className="flex items-center gap-3 group">
          <div className="p-2 bg-mango-accent rounded-xl text-black transition-transform group-hover:scale-110 duration-300">
            <MangoIcon className="w-6 h-6" />
          </div>
          <span className="text-2xl font-display font-black tracking-tighter text-white uppercase">
            Man<span className="text-mango-accent">go</span>
          </span>
        </Link>
        
        <div className="hidden md:flex items-center gap-8 text-[10px] font-black uppercase tracking-[0.2em] text-mango-muted">
          {navLinks.map((link) => {
            const isActive = pathname === link.href;
            return (
              <Link 
                key={link.name} 
                href={link.href} 
                className={`transition-all hover:text-white ${isActive ? 'text-mango-accent' : ''}`}
              >
                {link.name}
              </Link>
            );
          })}
        </div>

        <div className="flex items-center gap-4">
          <button className="bg-white/5 hover:bg-white/10 p-2 rounded-full border border-white/10 transition-colors">
            <Bell className="w-4 h-4 text-mango-muted" />
          </button>
          <div className="w-8 h-8 rounded-full bg-mango-accent/10 border border-mango-accent/30 flex items-center justify-center cursor-pointer hover:bg-mango-accent/20 transition-colors">
            <User className="w-4 h-4 text-mango-accent" />
          </div>
        </div>
      </div>
    </nav>
  );
}
