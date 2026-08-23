'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';
import { Lock, ArrowRight, Loader2 } from 'lucide-react';
import MangoIcon from '@/components/MangoIcon';

export default function LoginPage() {
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const router = useRouter();

  async function handleLogin(e: React.FormEvent) {
    e.preventDefault();
    setLoading(true);
    setError('');

    try {
      const res = await fetch('/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ password }),
      });

      if (res.ok) {
        router.push('/');
        router.refresh();
      } else {
        setError('ACCESS DENIED: INVALID SECURITY KEY');
      }
    } catch {
      setError('SYSTEM ERROR: UNABLE TO REACH AUTH SERVER');
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="min-h-screen bg-mango-bg flex items-center justify-center p-6 selection:bg-mango-accent selection:text-black">
      {/* Background Glow */}
      <div className="fixed inset-0 overflow-hidden pointer-events-none">
        <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[600px] h-[600px] bg-mango-accent/5 rounded-full blur-[120px]" />
      </div>

      <div className="w-full max-w-md animate-fade-in relative z-10">
        <div className="bg-mango-card border border-white/5 rounded-[2.5rem] p-12 shadow-2xl">
          {/* Logo Section */}
          <div className="flex flex-col items-center mb-12">
            <div className="p-5 bg-mango-accent rounded-3xl text-black mb-6 shadow-[0_0_40px_rgba(245,197,24,0.3)] transform hover:rotate-12 transition-transform duration-500">
              <MangoIcon className="w-10 h-10" />
            </div>
            <h1 className="text-4xl font-display font-black tracking-tighter text-white uppercase">
              Man<span className="text-mango-accent">go</span>
            </h1>
            <p className="text-mango-muted text-[10px] font-black uppercase tracking-[0.4em] mt-3 opacity-60">
              Security Terminal
            </p>
          </div>

          <form onSubmit={handleLogin} className="space-y-8">
            <div className="space-y-3">
              <label className="text-[10px] font-black uppercase tracking-[0.2em] text-mango-muted ml-1">
                Security Key
              </label>
              <div className="relative group">
                <div className="absolute inset-y-0 left-0 pl-5 flex items-center pointer-events-none">
                  <Lock className="w-5 h-5 text-mango-muted group-focus-within:text-mango-accent transition-colors" />
                </div>
                <input
                  type="password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••••••"
                  className="w-full bg-black/40 border border-white/5 rounded-2xl py-5 pl-14 pr-6 text-white placeholder-gray-700 focus:outline-none focus:ring-2 focus:ring-mango-accent/40 focus:border-mango-accent transition-all font-mono"
                  autoFocus
                />
              </div>
            </div>

            {error && (
              <div className="bg-red-500/10 border border-red-500/20 text-red-500 text-[9px] font-black uppercase p-4 rounded-xl text-center animate-pulse tracking-widest">
                {error}
              </div>
            )}

            <button
              type="submit"
              disabled={loading || !password}
              className="w-full bg-mango-accent hover:bg-mango-light text-black font-black py-5 rounded-2xl transition-all hover:scale-[1.02] active:scale-[0.98] shadow-xl shadow-mango-accent/20 flex items-center justify-center gap-3 uppercase tracking-widest group"
            >
              {loading ? (
                <Loader2 className="w-6 h-6 animate-spin" />
              ) : (
                <>
                  Authenticate
                  <ArrowRight className="w-5 h-5 group-hover:translate-x-2 transition-transform" />
                </>
              )}
            </button>
          </form>

          <div className="mt-12 text-center">
            <p className="text-[9px] text-mango-muted font-black uppercase tracking-widest leading-loose opacity-40">
              Encrypted Session<br />
              Hardware ID Logged
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}
