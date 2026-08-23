'use client';

import { useState, useEffect } from 'react';
import { useRouter, useSearchParams } from 'next/navigation';
import { Search, Loader2, ShieldAlert, ShieldCheck, ChevronLeft, ChevronRight } from 'lucide-react';
import Image from 'next/image';

interface HistoryEntry {
  brand: string | null;
  version: string | null;
  origin: string | null;
  last_login: string;
  blocked: boolean;
  block_reason: string | null;
}

interface PlayerData {
  player: string;
  history: HistoryEntry[];
  totalEntries: number;
  totalBlocked: number;
  mostUsedBrand: string;
  page: number;
  totalPages: number;
}

export default function LookupPage() {
  const router = useRouter();
  const searchParams = useSearchParams();

  const [query, setQuery] = useState(searchParams.get('player') || '');
  const [data, setData] = useState<PlayerData | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [page, setPage] = useState(parseInt(searchParams.get('page') || '1'));

  async function doSearch(playerName: string, p = 1) {
    if (!playerName.trim()) return;
    setLoading(true);
    setError('');
    try {
      const res = await fetch(`/api/history?player=${encodeURIComponent(playerName)}&page=${p}`);
      const json = await res.json();
      if (json.error) { setError(json.error); setData(null); }
      else setData(json);
    } catch {
      setError('Failed to connect to server.');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    const p = searchParams.get('player');
    const pg = parseInt(searchParams.get('page') || '1');
    if (p) { setQuery(p); setPage(pg); doSearch(p, pg); }
  }, [searchParams]);

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!query.trim()) return;
    setPage(1);
    router.push(`/lookup?player=${encodeURIComponent(query.trim())}&page=1`);
  }

  function changePage(newPage: number) {
    setPage(newPage);
    router.push(`/lookup?player=${encodeURIComponent(data!.player)}&page=${newPage}`);
  }

  return (
    <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 animate-fade-in">
      {/* Search Section */}
      <section className="mb-10">
        <div className="max-w-3xl">
          <h1 className="text-3xl font-display font-black mb-2 uppercase tracking-tight">Network <span className="text-mango-accent">Protection</span></h1>
          <p className="text-mango-muted mb-6">Investigate player login history and client signatures across the network.</p>
          <form onSubmit={handleSubmit} className="flex gap-2">
            <div className="relative flex-grow">
              <div className="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none">
                <Search className="h-5 w-5 text-gray-500" />
              </div>
              <input 
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                className="block w-full pl-10 pr-3 py-4 border border-white/10 rounded bg-mango-card text-white placeholder-gray-500 focus:outline-none focus:ring-2 focus:ring-mango-accent focus:border-transparent transition-all" 
                placeholder="Enter Minecraft username..." 
                type="text"
              />
            </div>
            <button 
              type="submit"
              disabled={loading || !query.trim()}
              className="bg-mango-accent hover:bg-yellow-500 text-black font-bold py-4 px-8 rounded transition-all transform active:scale-95 shadow-lg shadow-mango-accent/20 flex items-center gap-2"
            >
              {loading && <Loader2 className="w-4 h-4 animate-spin" />}
              Lookup
            </button>
          </form>
        </div>
      </section>

      {error && <div className="mb-8 p-4 bg-red-500/10 border border-red-500/20 text-red-500 rounded">{error}</div>}

      {/* Player Result Card */}
      {data && (
        <section className="mb-8">
          <div className="bg-mango-card border border-white/10 rounded-lg p-6 flex flex-col md:flex-row justify-between items-start md:items-center gap-6 shadow-xl">
            <div className="flex items-center gap-4">
              <div className="h-16 w-16 bg-mango-accent/10 border border-mango-accent/20 rounded flex items-center justify-center overflow-hidden">
                <img 
                  src={`https://minotar.net/helm/${data.player}/64`} 
                  alt={data.player}
                  className="w-full h-full"
                />
              </div>
              <div>
                <h2 className="text-2xl font-bold text-white leading-tight">{data.player}</h2>
                <p className="text-mango-accent text-sm font-medium uppercase tracking-wider italic">Verified Identity</p>
              </div>
            </div>
            <div className="grid grid-cols-2 lg:grid-cols-3 gap-8 w-full md:w-auto">
              <div>
                <p className="text-xs text-gray-500 uppercase font-bold tracking-widest mb-1">Total Logins</p>
                <p className="text-xl font-semibold text-white">{data.totalEntries.toLocaleString()}</p>
              </div>
              <div>
                <p className="text-xs text-gray-500 uppercase font-bold tracking-widest mb-1">Times Blocked</p>
                <p className={`text-xl font-semibold ${data.totalBlocked > 0 ? 'text-red-500' : 'text-green-500'}`}>{data.totalBlocked}</p>
              </div>
              <div className="hidden lg:block">
                <p className="text-xs text-gray-500 uppercase font-bold tracking-widest mb-1">Most Used Client</p>
                <p className="text-xl font-semibold text-mango-accent">{data.mostUsedBrand}</p>
              </div>
            </div>
          </div>
        </section>
      )}

      {/* Results Table */}
      {data && (
        <section className="bg-mango-card border border-white/10 rounded-lg overflow-hidden shadow-xl">
          <div className="px-6 py-4 border-b border-white/10 bg-white/5 flex justify-between items-center">
            <h3 className="font-display font-black text-lg uppercase tracking-tight">Connection <span className="text-mango-accent">History</span></h3>
            <span className="text-xs bg-mango-accent/10 text-mango-accent px-2 py-1 rounded border border-mango-accent/20 font-bold">LIVE FEED</span>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="text-gray-400 text-xs uppercase tracking-widest border-b border-white/5">
                  <th className="px-6 py-4 font-semibold">Client</th>
                  <th className="px-6 py-4 font-semibold">Version</th>
                  <th className="px-6 py-4 font-semibold">Origin</th>
                  <th className="px-6 py-4 font-semibold">Date & Time</th>
                  <th className="px-6 py-4 font-semibold">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-white/5 text-sm">
                {data.history.map((entry, i) => (
                  <tr 
                    key={i} 
                    className="transition-all hover:bg-white/5 border-l-4 border-l-transparent hover:border-l-mango-accent"
                  >
                    <td className={`px-6 py-4 font-medium ${entry.blocked ? 'text-red-400' : 'text-white'}`}>{entry.brand || 'Unknown'}</td>
                    <td className="px-6 py-4 text-gray-400">{entry.version || '—'}</td>
                    <td className="px-6 py-4 text-gray-500 max-w-[200px] truncate">{entry.origin || '—'}</td>
                    <td className="px-6 py-4 text-gray-400 italic text-xs">{entry.last_login}</td>
                    <td className="px-6 py-4">
                      {entry.blocked ? (
                        <div className="flex flex-col gap-1">
                          <span className="px-3 py-1 bg-red-500/10 text-red-500 text-[10px] font-black rounded-full border border-red-500/20 uppercase tracking-tighter w-fit">BLOCKED</span>
                          <span className="text-[9px] text-red-400/60 font-bold uppercase tracking-widest">{entry.block_reason || 'Security Intercept'}</span>
                        </div>
                      ) : (
                        <span className="px-3 py-1 bg-green-500/10 text-green-500 text-[10px] font-black rounded-full border border-green-500/20 uppercase tracking-tighter">ALLOWED</span>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="px-6 py-4 bg-white/5 border-t border-white/10 flex justify-between items-center">
            <span className="text-xs text-mango-muted italic font-bold">Page {data.page} of {data.totalPages}</span>
            <div className="flex gap-2">
              <button 
                disabled={data.page <= 1}
                onClick={() => changePage(data.page - 1)}
                className="px-3 py-1 border border-white/10 rounded text-gray-500 disabled:opacity-30 transition-all flex items-center gap-1 text-xs"
              >
                <ChevronLeft className="w-3 h-3" /> Previous
              </button>
              <button 
                disabled={data.page >= data.totalPages}
                onClick={() => changePage(data.page + 1)}
                className="px-3 py-1 border border-mango-accent/50 bg-mango-accent/10 text-mango-accent rounded hover:bg-mango-accent/20 transition-all flex items-center gap-1 text-xs font-bold"
              >
                Next <ChevronRight className="w-3 h-3" />
              </button>
            </div>
          </div>
        </section>
      )}

      {!data && !loading && !error && (
        <div className="text-center py-20 text-mango-muted">
          <Search className="w-12 h-12 mx-auto mb-4 opacity-20" />
          <p className="text-lg">Search for a player to view their connection history</p>
        </div>
      )}
    </main>
  );
}
