'use client';

import React, { useState, useEffect } from 'react';
import useSWR from 'swr';
import { Bar } from 'react-chartjs-2';
import {
  Chart as ChartJS,
  CategoryScale,
  LinearScale,
  BarElement,
  Title,
  Tooltip,
  Legend,
} from 'chart.js';
import { Globe, ChevronDown, ChevronUp, AlertTriangle, ChevronLeft, ChevronRight } from 'lucide-react';

ChartJS.register(CategoryScale, LinearScale, BarElement, Title, Tooltip, Legend);

const fetcher = (url: string) => fetch(url).then((r) => r.json());

export default function OriginsPage() {
  const [mounted, setMounted] = useState(false);
  const [expandedRow, setExpandedRow] = useState<string | null>(null);
  const [page, setPage] = useState(1);
  const { data, isLoading } = useSWR(`/api/origins?page=${page}`, fetcher, { refreshInterval: 15000 });

  useEffect(() => { setMounted(true); }, []);

  if (!mounted) return <div className="min-h-screen bg-mango-bg" />;

  const origins = data?.origins || [];
  const mostActive = origins[0]; // On first page
  const totalUnique = data?.totalUnique || 0;
  const totalPages = data?.totalPages || 1;

  const chartData = {
    labels: origins.slice(0, 5).map((o: any) => o.origin),
    datasets: [{
      label: 'Connections',
      data: origins.slice(0, 5).map((o: any) => o.total),
      backgroundColor: '#F5C518',
      borderRadius: 4,
      barThickness: 40,
    }]
  };

  return (
    <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 animate-fade-in">
      <div className="flex items-center gap-3 mb-8">
        <Globe className="h-8 w-8 text-mango-accent" />
        <h1 className="text-3xl font-display font-black uppercase tracking-tight">Origin <span className="text-mango-accent">Tracker</span></h1>
      </div>

      {/* Stat Cards */}
      <section className="grid grid-cols-1 md:grid-cols-3 gap-6 mb-8">
        <div className="bg-mango-card border border-white/5 p-6 rounded-lg hover:border-mango-accent transition-colors shadow-lg">
          <p className="text-gray-400 text-sm font-medium uppercase tracking-wider">Total Unique Origins</p>
          <h3 className="text-4xl font-display font-black mt-2 text-mango-accent">{isLoading && page === 1 ? '...' : totalUnique.toLocaleString()}</h3>
          <p className="text-xs text-green-500 mt-2 flex items-center gap-1 font-bold">
            <span className="w-1.5 h-1.5 bg-green-500 rounded-full animate-pulse" /> Live Tracking
          </p>
        </div>
        <div className="bg-mango-card border border-white/5 p-6 rounded-lg hover:border-mango-accent transition-colors shadow-lg">
          <p className="text-gray-400 text-sm font-medium uppercase tracking-wider">Top Origin (Page {page})</p>
          <h3 className="text-xl font-display font-black mt-2 truncate text-white">{mostActive?.origin || 'None'}</h3>
          <p className="text-xs text-gray-500 mt-2 italic font-bold">{(mostActive?.total || 0).toLocaleString()} Connections</p>
        </div>
        <div className="bg-mango-card border border-white/5 p-6 rounded-lg hover:border-mango-accent transition-colors shadow-lg border-l-4 border-l-red-500">
          <p className="text-gray-400 text-sm font-bold uppercase tracking-wider">Most Blocked Origin</p>
          <h3 className="text-xl font-display font-black mt-2 truncate text-red-400">{isLoading ? '...' : data?.mostBlocked?.origin || 'None'}</h3>
          <p className="text-xs text-red-500 mt-2 font-black uppercase tracking-widest">
            {isLoading ? '...' : (data?.mostBlocked?.cnt || 0).toLocaleString()} Intercepts
          </p>
        </div>
      </section>

      {/* Chart Section (Only on Page 1) */}
      {page === 1 && (
        <section className="bg-mango-card border border-white/5 rounded-lg p-6 mb-8 shadow-xl">
          <h2 className="text-lg font-display font-black mb-6 flex items-center gap-2 uppercase tracking-tight">
            <span className="w-1 h-6 bg-mango-accent rounded-full"></span>
            Top 5 Origins by <span className="text-mango-accent">Connection Count</span>
          </h2>
          <div className="h-[300px] w-full">
            <Bar 
              data={chartData} 
              options={{ 
                maintainAspectRatio: false, 
                plugins: { legend: { display: false } },
                scales: {
                  y: { grid: { color: '#222222' }, ticks: { color: '#666' } },
                  x: { grid: { display: false }, ticks: { color: '#666' } }
                }
              }} 
            />
          </div>
        </section>
      )}

      {/* Detailed Analysis Table */}
      <section className="bg-mango-card border border-white/5 rounded-lg overflow-hidden shadow-xl">
        <div className="p-6 border-b border-white/5 flex justify-between items-center">
          <h2 className="text-lg font-display font-black uppercase tracking-tight">Detailed <span className="text-mango-accent">Origin Analysis</span></h2>
          <div className="flex items-center gap-4">
             <span className="text-[10px] font-bold text-mango-muted uppercase tracking-widest">Page {page} of {totalPages}</span>
             <div className="flex gap-2">
                <button 
                  disabled={page <= 1}
                  onClick={() => { setPage(p => p - 1); setExpandedRow(null); }}
                  className="p-1 bg-white/5 rounded border border-white/10 disabled:opacity-20 hover:bg-white/10 transition-colors"
                >
                  <ChevronLeft className="w-4 h-4 text-mango-accent" />
                </button>
                <button 
                  disabled={page >= totalPages}
                  onClick={() => { setPage(p => p + 1); setExpandedRow(null); }}
                  className="p-1 bg-white/5 rounded border border-white/10 disabled:opacity-20 hover:bg-white/10 transition-colors"
                >
                  <ChevronRight className="w-4 h-4 text-mango-accent" />
                </button>
             </div>
          </div>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse">
            <thead>
              <tr className="bg-black/20 text-gray-400 text-xs uppercase tracking-widest border-b border-white/5">
                <th className="px-6 py-4 font-semibold">Origin Website</th>
                <th className="px-6 py-4 font-semibold">Total Connections</th>
                <th className="px-6 py-4 font-semibold">Blocked Connections</th>
                <th className="px-6 py-4 font-semibold">Allow Rate</th>
                <th className="px-6 py-4 font-semibold text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-white/5">
              {origins.length > 0 ? origins.map((row: any) => {
                const isExpanded = expandedRow === row.origin;
                const allowRate = ((row.total - row.blocked) / row.total * 100);
                const isHighRisk = allowRate < 30;

                return (
                  <React.Fragment key={row.origin}>
                    <tr 
                      className={`cursor-pointer transition-colors hover:bg-white/5 border-l-2 border-transparent hover:border-l-mango-accent ${isHighRisk ? 'bg-red-500/[0.02]' : ''}`}
                      onClick={() => setExpandedRow(isExpanded ? null : row.origin)}
                    >
                      <td className="px-6 py-4 font-medium flex items-center gap-2">
                        {isExpanded ? <ChevronUp className="w-4 h-4 text-mango-accent" /> : <ChevronDown className="w-4 h-4 text-mango-accent" />}
                        <span className="truncate max-w-[250px]">{row.origin || 'Direct Connection'}</span>
                      </td>
                      <td className="px-6 py-4 font-bold">{row.total.toLocaleString()}</td>
                      <td className="px-6 py-4 text-red-400 font-bold">{row.blocked.toLocaleString()}</td>
                      <td className={`px-6 py-4 font-black ${isHighRisk ? 'text-red-500' : 'text-green-500'}`}>
                        {allowRate.toFixed(1)}%
                      </td>
                      <td className="px-6 py-4 text-right">
                        <span className="text-mango-muted text-[9px] font-black uppercase tracking-tighter bg-white/5 px-2 py-1 rounded border border-white/5">Analyze</span>
                      </td>
                    </tr>
                    {isExpanded && (
                      <tr className="bg-white/[0.02]">
                        <td colSpan={5} className="px-12 py-6 border-l-4 border-mango-accent animate-fade-in">
                          <div className="flex flex-col md:flex-row justify-between gap-8">
                            <div className="max-w-md">
                              <h4 className={`text-xs font-black mb-3 uppercase tracking-widest ${isHighRisk ? 'text-red-400' : 'text-mango-accent'}`}>
                                Security intelligence: {row.origin}
                              </h4>
                              <p className="text-xs text-mango-muted leading-relaxed">
                                {isHighRisk 
                                  ? 'SECURITY ALERT: This origin exhibits behavior consistent with automated proxy scrapers or targeted bot attacks. Recommend keeping blocking filters active.' 
                                  : 'TRAFFIC VERIFIED: This origin is generating high-quality player connections. Performance metrics are within expected parameters.'}
                              </p>
                            </div>
                            <div className="flex gap-4">
                                <div className="p-4 bg-black/40 rounded-xl border border-white/5 flex flex-col items-center justify-center min-w-[100px]">
                                    <span className="text-[10px] font-bold text-mango-muted uppercase tracking-widest mb-1">Allowed</span>
                                    <span className="text-lg font-black text-white">{(row.total - row.blocked).toLocaleString()}</span>
                                </div>
                                <div className="p-4 bg-black/40 rounded-xl border border-white/5 flex flex-col items-center justify-center min-w-[100px]">
                                    <span className="text-[10px] font-bold text-mango-muted uppercase tracking-widest mb-1">Blocked</span>
                                    <span className="text-lg font-black text-red-500">{row.blocked.toLocaleString()}</span>
                                </div>
                            </div>
                          </div>
                        </td>
                      </tr>
                    )}
                  </React.Fragment>
                );
              }) : (
                <tr>
                  <td colSpan={5} className="py-20 text-center text-mango-muted italic font-bold">
                    {isLoading ? 'Scanning origins...' : 'No origins detected in this range.'}
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </section>
    </main>
  );
}

