'use client';

import React, { useState, useEffect, useMemo } from 'react';
import useSWR from 'swr';
import { 
  Users, 
  ShieldAlert, 
  Percent, 
  Swords,
  RefreshCw
} from 'lucide-react';
import {
  Chart as ChartJS,
  ArcElement,
  Tooltip,
  Legend,
  CategoryScale,
  LinearScale,
} from 'chart.js';
import { Doughnut } from 'react-chartjs-2';
import dynamic from 'next/dynamic';

const WorldMap = dynamic(() => import('@/components/WorldMap'), { ssr: false });

ChartJS.register(ArcElement, Tooltip, Legend, CategoryScale, LinearScale);

const fetcher = (url: string) => fetch(url).then((r) => r.json());

export default function Overview() {
  const [mounted, setMounted] = useState(false);
  const { data, mutate, isValidating } = useSWR('/api/stats', fetcher, { refreshInterval: 5000 });

  useEffect(() => { setMounted(true); }, []);

  const stats = useMemo(() => data || {}, [data]);
  const brands = useMemo(() => stats.brandPopularity || [], [stats.brandPopularity]);
  const recentBlocked = useMemo(() => stats.recentBlocked || [], [stats.recentBlocked]);

  const chartData = useMemo(() => ({
    labels: brands.map((b: any) => b.brand),
    datasets: [{
      data: brands.map((b: any) => b.cnt),
      backgroundColor: [
        '#F5C518', '#eeeeee', '#3b82f6', '#ef4444', '#a855f7', '#10b981', '#f97316', '#06b6d4', '#8b5cf6', '#ec4899', '#71717a', '#444444'
      ],
      borderWidth: 0,
      hoverOffset: 10
    }]
  }), [brands]);

  if (!mounted) return <div className="min-h-screen bg-mango-bg" />;

  return (
    <main className="max-w-7xl mx-auto px-6 py-10 space-y-8 animate-fade-in">
      <header className="flex flex-col md:flex-row md:items-end justify-between gap-4">
        <div>
          <h1 className="text-3xl font-display font-black text-white uppercase tracking-tight">Network <span className="text-mango-accent">Dashboard</span></h1>
          <p className="text-mango-muted">Real-time protection metrics for your Minecraft network.</p>
        </div>
        <div className="flex items-center gap-4">
          <button onClick={() => mutate()} className="flex items-center gap-2 text-xs font-bold text-mango-accent uppercase hover:underline">
            <RefreshCw className={`w-3 h-3 ${isValidating ? 'animate-spin' : ''}`} />
            Sync Now
          </button>
          <div className="text-sm text-mango-muted flex items-center gap-2">
            <span className="w-2 h-2 rounded-full bg-green-500 animate-pulse"></span> System Live
          </div>
        </div>
      </header>

      <section className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <StatCard title="Total Players Logged" val={stats.totalPlayers} sub="Unique identities verified" icon={<Users className="w-6 h-6 text-blue-400" />} />
        <StatCard title="Connections Blocked" val={stats.totalBlocked} sub="Malicious bot attempts" icon={<Swords className="w-6 h-6 text-red-400" />} />
        <StatCard title="Block Rate %" val={stats.blockRate} sub="Mango firewall efficiency" icon={<Percent className="w-6 h-6 text-mango-accent" />} isPercent />
      </section>

      <section className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-1 bg-mango-card p-8 rounded-xl border border-white/5 flex flex-col items-center shadow-xl">
          <h3 className="text-lg font-display font-black text-white mb-6 w-full text-left uppercase tracking-tight">Client <span className="text-mango-accent">Popularity</span></h3>
          <div className="relative w-full aspect-square max-w-[220px]">
            <Doughnut data={chartData} options={{ cutout: '75%', plugins: { legend: { display: false } }, maintainAspectRatio: false }} />
          </div>
          <div className="mt-8 space-y-3 w-full">
            {brands.slice(0, 10).map((b: any, i: number) => (
              <BrandItem key={b.brand} brand={b.brand} cnt={b.cnt} total={brands.reduce((acc: any, c: any) => acc + c.cnt, 0)} color={chartData.datasets[0].backgroundColor[i]} />
            ))}
          </div>
        </div>

        <div className="lg:col-span-2 bg-mango-card p-8 rounded-xl border border-white/5 shadow-xl min-h-[400px] flex flex-col">
          <h3 className="text-lg font-display font-black text-white mb-6 uppercase tracking-tight">Global <span className="text-mango-accent">Traffic Surface</span></h3>
          <div className="flex-1 relative"><WorldMap data={stats.countries || {}} /></div>
        </div>
      </section>

      <section className="bg-mango-card p-8 rounded-xl border border-white/5 shadow-xl">
        <h3 className="text-lg font-display font-black text-white mb-6 uppercase tracking-tight">Recent <span className="text-mango-accent">Security Logs</span></h3>
        <div className="overflow-x-auto">
          <table className="w-full text-left">
            <thead>
              <tr className="text-mango-muted text-xs uppercase tracking-widest border-b border-white/5">
                <th className="pb-4 font-semibold text-[#F5C518]">Event</th>
                <th className="pb-4 font-semibold">User/IP</th>
                <th className="pb-4 font-semibold">Timestamp</th>
                <th className="pb-4 font-semibold">Action</th>
              </tr>
            </thead>
            <tbody className="text-sm">
              {recentBlocked.map((log: any, i: number) => (
                <tr key={i} className="border-b border-white/5 hover:bg-white/5 transition-colors text-xs">
                  <td className="py-4">
                    <div className="flex flex-col">
                      <span className="text-white font-bold">{log.block_reason || 'Access Denied'}</span>
                      <span className="text-[8px] text-red-500/50 font-black uppercase">Security Violation</span>
                    </div>
                  </td>
                  <td className="py-4 font-mono text-mango-muted">{log.player_name || log.origin || 'Unknown'}</td>
                  <td className="py-4 text-mango-muted italic">{log.last_login}</td>
                  <td className="py-4"><span className="bg-red-500/10 text-red-500 px-3 py-1 rounded-full text-[9px] font-black uppercase border border-red-500/20">REJECTED</span></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
    </main>
  );
}

function StatCard({ title, val, sub, icon, isPercent }: any) {
  return (
    <div className="bg-mango-card p-6 rounded-xl border border-white/5 flex flex-col gap-4 shadow-xl">
       <div className="flex items-center justify-between">{icon}</div>
       <div>
         <p className="text-mango-muted text-xs font-bold uppercase">{title}</p>
         <h2 className="text-4xl font-black text-white mt-1">{(val || 0).toLocaleString()}{isPercent && <span className="text-mango-accent text-2xl">%</span>}</h2>
       </div>
       <p className="text-[10px] text-mango-muted italic border-t border-white/5 pt-4">{sub}</p>
    </div>
  );
}

function BrandItem({ brand, cnt, total, color }: any) {
  const percent = total > 0 ? ((cnt / total) * 100).toFixed(1) : '0';
  return (
    <div className="flex items-center justify-between group">
      <div className="flex items-center gap-3">
        <span className="w-2 h-2 rounded-full" style={{ backgroundColor: color || '#444' }}></span>
        <span className="text-[10px] font-black uppercase text-mango-muted group-hover:text-white transition-colors">{brand}</span>
      </div>
      <div className="flex items-center gap-3">
        <span className="text-[10px] font-black text-white">{cnt.toLocaleString()}</span>
        <span className="text-[9px] font-bold text-mango-accent/50">{percent}%</span>
      </div>
    </div>
  );
}
