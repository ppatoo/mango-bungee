'use client';

import { useState, useEffect } from 'react';
import useSWR from 'swr';
import { 
  ShieldAlert, 
  Search, 
  ChevronLeft, 
  ChevronRight,
  Filter
} from 'lucide-react';

const fetcher = (url: string) => fetch(url).then((r) => r.json());

export default function LogsPage() {
  const [mounted, setMounted] = useState(false);
  const [playerName, setPlayerName] = useState('');
  const [page, setPage] = useState(1);
  const { data, isLoading } = useSWR(`/api/logs?playerName=${playerName}&page=${page}`, fetcher, { refreshInterval: 10000 });

  useEffect(() => { setMounted(true); }, []);

  if (!mounted) return <div className="min-h-screen bg-mango-bg" />;

  const logs = data?.logs || [];
  const totalLogs = data?.total || 0;
  const totalPages = Math.ceil(totalLogs / 20) || 1;

  return (
    <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 animate-fade-in">
      {/* Page Header */}
      <div className="flex items-center gap-3 mb-8">
        <div className="p-3 bg-red-500/10 rounded-full">
          <ShieldAlert className="w-8 h-8 text-red-500" />
        </div>
        <div>
          <h1 className="text-3xl font-display font-black uppercase tracking-tight">Block <span className="text-mango-accent">Log</span></h1>
          <p className="text-mango-muted text-sm font-bold">Reviewing intercepted unauthorized connections.</p>
        </div>
      </div>

      {/* Filter Bar */}
      <section className="bg-mango-card rounded-xl border border-white/5 p-6 mb-8 shadow-xl">
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
          <div className="space-y-1 col-span-2">
            <label className="text-[10px] font-bold uppercase tracking-widest text-mango-muted">Search Player</label>
            <div className="relative">
              <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-mango-muted" />
              <input 
                value={playerName}
                onChange={(e) => { setPlayerName(e.target.value); setPage(1); }}
                className="w-full bg-black/40 border-white/5 pl-10 pr-4 py-2 rounded-lg text-sm focus:ring-mango-accent focus:border-mango-accent transition-all text-white" 
                placeholder="Search by username..." 
                type="text"
              />
            </div>
          </div>
          <div className="flex items-end col-span-2">
            <button className="w-full bg-mango-accent hover:bg-mango-dark text-black font-bold py-2 px-4 rounded-lg transition-colors flex items-center justify-center gap-2 uppercase text-xs tracking-widest">
              <Filter className="w-4 h-4" />
              Apply System Filters
            </button>
          </div>
        </div>
      </section>

      {/* Log Table */}
      <section className="bg-mango-card rounded-xl border border-white/5 overflow-hidden shadow-xl">
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse">
            <thead>
              <tr className="bg-black/20 text-mango-muted text-[10px] uppercase tracking-widest font-bold">
                <th className="px-6 py-4 font-black">Player Identity</th>
                <th className="px-6 py-4 font-black">Client Brand</th>
                <th className="px-6 py-4 font-black">Version</th>
                <th className="px-6 py-4 font-black">Origin Surface</th>
                <th className="px-6 py-4 font-black">Date & Time</th>
                <th className="px-6 py-4 font-black">Block Reason</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-white/5">
                {logs.length > 0 ? logs.map((log: any, i: number) => (
                <tr key={i} className="hover:bg-mango-accent/10 transition-colors group border-l-2 border-transparent hover:border-l-mango-accent">
                  <td className="px-6 py-4">
                    <div className="flex items-center gap-3">
                      <div className="w-8 h-8 bg-black/40 rounded flex items-center justify-center font-mono text-[10px] border border-mango-accent/20 font-bold">
                        {log.player_name?.charAt(0).toUpperCase() || '?'}
                      </div>
                      <span className="font-bold text-sm text-white">{log.player_name || 'Anonymous'}</span>
                    </div>
                  </td>
                  <td className="px-6 py-4 text-xs font-medium text-mango-muted group-hover:text-white">{log.brand || 'Unknown'}</td>
                  <td className="px-6 py-4 text-xs font-medium text-mango-muted group-hover:text-white">{log.version || '—'}</td>
                  <td className={`px-6 py-4 text-xs font-medium ${log.origin ? 'text-red-400' : 'text-mango-muted'}`}>{log.origin || 'Direct'}</td>
                  <td className="px-6 py-4 text-xs font-medium text-mango-muted italic">{log.last_login}</td>
                  <td className="px-6 py-4">
                    <span className="inline-flex items-center px-2.5 py-1 rounded-full text-[9px] font-black uppercase tracking-tighter bg-red-900/40 text-red-400 border border-red-500/30">
                      {log.block_reason || 'Security Intercept'}
                    </span>
                  </td>
                </tr>
              )) : (
                <tr>
                  <td colSpan={6} className="py-20 text-center text-mango-muted italic font-bold">
                    {isLoading ? 'Decrypting security logs...' : 'No intercepted connections matching filters.'}
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>

        {/* Pagination */}
        <div className="px-6 py-4 bg-black/20 border-t border-white/5 flex items-center justify-between">
          <span className="text-[10px] font-bold text-mango-muted uppercase tracking-widest">
            Showing <span className="text-mango-accent">{logs.length}</span> of {totalLogs.toLocaleString()} Intrusions
          </span>
          <div className="flex gap-2">
            <button 
              disabled={page <= 1}
              onClick={() => setPage(p => p - 1)}
              className="px-3 py-1 bg-black/40 border border-white/10 rounded text-mango-muted hover:text-mango-accent transition-colors text-[10px] font-bold uppercase tracking-widest disabled:opacity-30"
            >
              <ChevronLeft className="w-4 h-4 inline mr-1" /> Prev
            </button>
            <div className="px-4 py-1 bg-mango-accent text-black font-black rounded text-[10px] flex items-center">{page}</div>
            <button 
              disabled={page >= totalPages}
              onClick={() => setPage(p => p + 1)}
              className="px-3 py-1 bg-black/40 border border-white/10 rounded text-mango-muted hover:text-mango-accent transition-colors text-[10px] font-bold uppercase tracking-widest disabled:opacity-30"
            >
              Next <ChevronRight className="w-4 h-4 inline ml-1" />
            </button>
          </div>
        </div>
      </section>
    </main>
  );
}
