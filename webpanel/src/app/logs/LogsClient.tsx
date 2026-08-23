'use client';

import { useState, useEffect, useCallback } from 'react';
import { useRouter, useSearchParams } from 'next/navigation';
import { ShieldAlert, Search, ChevronLeft, ChevronRight } from 'lucide-react';

interface LogEntry {
  id: number;
  player_name: string;
  brand: string | null;
  version: string | null;
  origin: string | null;
  last_login: string;
  block_reason: string | null;
}

function getReasonStyle(reason: string | null) {
  const r = (reason || '').toLowerCase();
  if (r.includes('vpn')) return { label: 'VPN/Proxy', color: '#a855f7', bg: 'bg-purple-500/10 border-purple-500/20' };
  if (r.includes('brand')) return { label: 'Blocked Brand', color: '#ef4444', bg: 'bg-red-500/10 border-red-500/20' };
  if (r.includes('origin')) return { label: 'Blocked Origin', color: '#f97316', bg: 'bg-orange-500/10 border-orange-500/20' };
  if (r.includes('word')) return { label: 'Username', color: '#eab308', bg: 'bg-yellow-500/10 border-yellow-500/20' };
  if (r.includes('version')) return { label: 'Blocked Version', color: '#3b82f6', bg: 'bg-blue-500/10 border-blue-500/20' };
  return { label: 'Blocked', color: '#ef4444', bg: 'bg-red-500/10 border-red-500/20' };
}

export default function LogsClient() {
  const router = useRouter();
  const searchParams = useSearchParams();

  const [logs, setLogs] = useState<LogEntry[]>([]);
  const [total, setTotal] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [loading, setLoading] = useState(false);

  const [player, setPlayer] = useState(searchParams.get('player') || '');
  const [brand, setBrand] = useState(searchParams.get('brand') || '');
  const [origin, setOrigin] = useState(searchParams.get('origin') || '');
  const [date, setDate] = useState(searchParams.get('date') || '');
  const page = parseInt(searchParams.get('page') || '1');

  const fetchLogs = useCallback(async (p: number) => {
    setLoading(true);
    try {
      const params = new URLSearchParams({ page: String(p) });
      if (player) params.set('player', player);
      if (brand) params.set('brand', brand);
      if (origin) params.set('origin', origin);
      if (date) params.set('date', date);

      const res = await fetch(`/api/logs?${params}`);
      const data = await res.json();
      setLogs(data.logs || []);
      setTotal(data.total || 0);
      setTotalPages(data.totalPages || 1);
    } finally {
      setLoading(false);
    }
  }, [player, brand, origin, date]);

  useEffect(() => {
    fetchLogs(page);
  }, [fetchLogs, page]);

  function applyFilters(e: React.FormEvent) {
    e.preventDefault();
    const params = new URLSearchParams({ page: '1' });
    if (player) params.set('player', player);
    if (brand) params.set('brand', brand);
    if (origin) params.set('origin', origin);
    if (date) params.set('date', date);
    router.push(`/logs?${params}`);
  }

  function changePage(newPage: number) {
    const params = new URLSearchParams(searchParams.toString());
    params.set('page', String(newPage));
    router.push(`/logs?${params}`);
  }

  return (
    <div className="max-w-7xl mx-auto px-4 md:px-6 py-10 space-y-8 animate-fade-in">
      {/* Header */}
      <div className="flex items-center gap-3">
        <div className="p-3 bg-red-500/10 rounded-full">
          <ShieldAlert className="w-8 h-8 text-red-500" />
        </div>
        <div>
          <h1 className="text-3xl font-bold text-white">Block Log</h1>
          <p className="text-[#999] text-sm">
            {loading ? 'Loading...' : `Reviewing ${total.toLocaleString()} intercepted unauthorized connections.`}
          </p>
        </div>
      </div>

      {/* Filters */}
      <section className="bg-[#1a1a1a] rounded-xl border border-[#333] p-6 shadow-xl">
        <form onSubmit={applyFilters} className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-5 gap-4">
          {[
            { label: 'Username', value: player, onChange: setPlayer, placeholder: 'Search player...' },
            { label: 'Client Name', value: brand, onChange: setBrand, placeholder: 'e.g. EaglercraftX' },
            { label: 'Origin Website', value: origin, onChange: setOrigin, placeholder: 'e.g. example.com' },
          ].map(({ label, value, onChange, placeholder }) => (
            <div key={label} className="space-y-1">
              <label className="text-xs font-semibold uppercase tracking-wider text-[#999]">{label}</label>
              <input
                type="text"
                value={value}
                onChange={(e) => onChange(e.target.value)}
                placeholder={placeholder}
                className="w-full bg-[#111] border border-[#333] rounded-lg px-3 py-2 text-sm text-white placeholder-[#555] focus:border-[#F5C518] focus:ring-1 focus:ring-[#F5C518]/30 focus:outline-none transition"
              />
            </div>
          ))}
          <div className="space-y-1">
            <label className="text-xs font-semibold uppercase tracking-wider text-[#999]">Date</label>
            <input
              type="date"
              value={date}
              onChange={(e) => setDate(e.target.value)}
              className="w-full bg-[#111] border border-[#333] rounded-lg px-3 py-2 text-sm text-white focus:border-[#F5C518] focus:ring-1 focus:ring-[#F5C518]/30 focus:outline-none transition"
            />
          </div>
          <div className="flex items-end">
            <button
              type="submit"
              className="w-full bg-[#F5C518] hover:bg-yellow-400 text-black font-bold py-2 px-4 rounded-lg transition flex items-center justify-center gap-2"
            >
              <Search className="w-4 h-4" />
              Apply Filters
            </button>
          </div>
        </form>
      </section>

      {/* Table */}
      <section className="bg-[#1a1a1a] rounded-xl border border-[#333] overflow-hidden shadow-xl">
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse">
            <thead>
              <tr className="bg-[#161616] text-[#666] text-xs uppercase tracking-wider">
                <th className="px-6 py-4 font-semibold">Player</th>
                <th className="px-6 py-4 font-semibold">Client</th>
                <th className="px-6 py-4 font-semibold">Version</th>
                <th className="px-6 py-4 font-semibold">Origin</th>
                <th className="px-6 py-4 font-semibold">Date & Time</th>
                <th className="px-6 py-4 font-semibold">Block Reason</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#222]">
              {loading ? (
                Array.from({ length: 8 }).map((_, i) => (
                  <tr key={i}>
                    <td colSpan={6} className="px-6 py-4">
                      <div className="h-4 bg-white/5 rounded animate-pulse" />
                    </td>
                  </tr>
                ))
              ) : logs.length === 0 ? (
                <tr>
                  <td colSpan={6} className="px-6 py-16 text-center text-[#555]">
                    <ShieldAlert className="w-10 h-10 mx-auto mb-3 opacity-30" />
                    No blocked connections match your filters.
                  </td>
                </tr>
              ) : (
                logs.map((log) => {
                  const style = getReasonStyle(log.block_reason);
                  return (
                    <tr key={log.id} className="hover:bg-[#F5C518]/5 transition-colors">
                      <td className="px-6 py-4">
                        <div className="flex items-center gap-3">
                          <div className="w-8 h-8 bg-[#222] rounded border border-[#F5C518]/20 flex items-center justify-center font-mono text-xs text-[#F5C518] font-bold">
                            {log.player_name[0]?.toUpperCase()}
                          </div>
                          <span className="font-medium text-white">{log.player_name}</span>
                        </div>
                      </td>
                      <td className="px-6 py-4 text-sm text-[#999]">{log.brand || '—'}</td>
                      <td className="px-6 py-4 text-sm text-[#999]">{log.version || '—'}</td>
                      <td className="px-6 py-4 text-sm text-[#999] max-w-[160px] truncate">{log.origin || '—'}</td>
                      <td className="px-6 py-4 text-sm text-[#666]">{log.last_login}</td>
                      <td className="px-6 py-4">
                        <span
                          className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-bold border ${style.bg}`}
                          style={{ color: style.color }}
                        >
                          {style.label}
                        </span>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>

        {/* Pagination */}
        <div className="px-6 py-4 bg-white/3 border-t border-[#333] flex items-center justify-between">
          <span className="text-sm text-[#666]">
            Showing{' '}
            <span className="text-[#F5C518]">
              {Math.min((page - 1) * 15 + 1, total)}–{Math.min(page * 15, total)}
            </span>{' '}
            of {total.toLocaleString()} results
          </span>
          <div className="flex gap-1">
            <button
              disabled={page <= 1}
              onClick={() => changePage(page - 1)}
              className="p-1.5 border border-[#333] rounded text-[#999] hover:text-[#F5C518] transition disabled:opacity-40 disabled:cursor-not-allowed"
            >
              <ChevronLeft className="w-4 h-4" />
            </button>
            {Array.from({ length: Math.min(5, totalPages) }, (_, i) => {
              const p = Math.max(1, Math.min(page - 2, totalPages - 4)) + i;
              return (
                <button
                  key={p}
                  onClick={() => changePage(p)}
                  className={`px-3 py-1 rounded text-sm font-bold transition ${
                    p === page
                      ? 'bg-[#F5C518] text-black'
                      : 'border border-[#333] text-[#999] hover:text-[#F5C518]'
                  }`}
                >
                  {p}
                </button>
              );
            })}
            <button
              disabled={page >= totalPages}
              onClick={() => changePage(page + 1)}
              className="p-1.5 border border-[#333] rounded text-[#999] hover:text-[#F5C518] transition disabled:opacity-40 disabled:cursor-not-allowed"
            >
              <ChevronRight className="w-4 h-4" />
            </button>
          </div>
        </div>
      </section>
    </div>
  );
}
