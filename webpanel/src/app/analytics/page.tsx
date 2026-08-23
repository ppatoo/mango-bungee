'use client';

import React, { useState, useEffect, useMemo } from 'react';
import useSWR from 'swr';
import { Bar, Line, Pie } from 'react-chartjs-2';
import {
  Chart as ChartJS,
  CategoryScale,
  LinearScale,
  BarElement,
  PointElement,
  LineElement,
  ArcElement,
  Title,
  Tooltip,
  Legend,
  Filler,
} from 'chart.js';
import { BarChart3, Globe, Layers, Clock, TrendingUp, ShieldCheck, ShieldAlert } from 'lucide-react';
import dynamic from 'next/dynamic';

const WorldMap = dynamic(() => import('@/components/WorldMap'), { ssr: false });

ChartJS.register(CategoryScale, LinearScale, BarElement, PointElement, LineElement, ArcElement, Title, Tooltip, Legend, Filler);

const fetcher = (url: string) => fetch(url).then((r) => r.json());

export default function AnalyticsPage() {
  const [mounted, setMounted] = useState(false);
  const [range, setRange] = useState('7d');
  const { data, isLoading } = useSWR(`/api/analytics?range=${range}`, fetcher, { refreshInterval: 30000 });

  useEffect(() => { setMounted(true); }, []);

  // Memoize data to prevent stack overflow/re-render loops
  const stats = useMemo(() => {
    if (!data) return { daily: [], summary: { total: 0, unique: 0, eagler: 0, java: 0 }, brands: [], versions: [], countries: {} };
    return data;
  }, [data]);

  const platformData = useMemo(() => ({
    labels: ['Java Edition', 'Eaglercraft'],
    datasets: [{
      data: [stats.summary.java, stats.summary.eagler],
      backgroundColor: ['#3b82f6', '#F5C518'],
      borderWidth: 0,
    }]
  }), [stats.summary]);

  const trendData = useMemo(() => ({
    labels: stats.daily.map((d: any) => d.day),
    datasets: [
      {
        label: 'Allowed',
        data: stats.daily.map((d: any) => d.allowed),
        borderColor: '#F5C518',
        backgroundColor: 'rgba(245, 197, 24, 0.1)',
        fill: true,
        tension: 0.4
      },
      {
        label: 'Blocked',
        data: stats.daily.map((d: any) => d.blocked),
        borderColor: '#ef4444',
        backgroundColor: 'rgba(239, 68, 68, 0.1)',
        fill: true,
        tension: 0.4
      }
    ]
  }), [stats.daily]);

  if (!mounted) return <div className="min-h-screen bg-mango-bg" />;

  if (data?.error) {
    return (
      <main className="max-w-7xl mx-auto p-6 flex flex-col items-center justify-center min-h-[60vh] animate-fade-in">
        <div className="bg-red-500/10 border border-red-500/20 p-8 rounded-[2rem] text-center max-w-md">
          <ShieldAlert className="w-12 h-12 text-red-500 mx-auto mb-4" />
          <h2 className="text-xl font-display font-black text-white uppercase mb-2">Data Connectivity <span className="text-red-500">Error</span></h2>
          <p className="text-sm text-mango-muted mb-6">{data.error}</p>
          <button onClick={() => window.location.reload()} className="bg-red-500 hover:bg-red-600 text-white font-black py-2 px-6 rounded-lg text-xs uppercase tracking-widest transition-colors">Retry Connection</button>
        </div>
      </main>
    );
  }
  const chartOptions = {
    responsive: true,
    maintainAspectRatio: false,
    plugins: { legend: { display: false } },
    scales: {
      y: { grid: { color: '#222222' }, ticks: { color: '#666', font: { size: 10 } } },
      x: { grid: { display: false }, ticks: { color: '#666', font: { size: 10 } } }
    }
  };

  return (
    <main className="max-w-7xl mx-auto p-6 space-y-8 min-h-screen animate-fade-in pb-20">
      <header className="flex flex-col md:flex-row md:items-center justify-between gap-6">
        <div className="flex items-center space-x-4">
          <div className="p-3 bg-mango-accent rounded-2xl text-black shadow-lg shadow-mango-accent/20">
            <BarChart3 className="h-6 w-6" />
          </div>
          <div>
            <h1 className="text-3xl font-display font-black uppercase tracking-tight">Advanced <span className="text-mango-accent">Analytics</span></h1>
            <p className="text-mango-muted text-xs font-bold uppercase tracking-widest mt-1">Global Intelligence</p>
          </div>
        </div>
        <div className="flex bg-mango-card p-1 rounded-xl border border-white/5">
          {['24h', '7d', '30d', 'all'].map((r) => (
            <button key={r} onClick={() => setRange(r)} className={`px-6 py-2 rounded-lg text-[10px] font-black uppercase tracking-widest transition-all ${range === r ? 'bg-mango-accent text-black' : 'text-mango-muted hover:text-white'}`}>
              {r}
            </button>
          ))}
        </div>
      </header>

      <section className="grid grid-cols-1 md:grid-cols-4 gap-6">
        <StatCard loading={isLoading} title="Network Volume" val={stats.summary.total} sub={range === 'all' ? "Total Lifetime Connections" : `Connections in ${range}`} icon={<TrendingUp className="w-5 h-5" />} />
        <StatCard loading={isLoading} title="Java Presence" val={`${((stats.summary.java / (stats.summary.unique || 1)) * 100).toFixed(1)}%`} sub={`${stats.summary.java.toLocaleString()} Unique Users`} color="border-b-blue-500" />
        <StatCard loading={isLoading} title="Eaglercraft" val={`${((stats.summary.eagler / (stats.summary.unique || 1)) * 100).toFixed(1)}%`} sub={`${stats.summary.eagler.toLocaleString()} Unique Users`} color="border-b-mango-accent" />
        <StatCard loading={isLoading} title="Active Users" val={stats.summary.unique} sub={`Total Unique in ${range}`} />
      </section>

      <section className="grid grid-cols-1 lg:grid-cols-3 gap-8">
        <div className="bg-mango-card p-8 rounded-[2rem] border border-white/5 shadow-2xl">
          <div className="flex justify-between items-start mb-8">
            <h4 className="text-sm font-display font-black uppercase tracking-widest">Platform <span className="text-mango-accent">Distribution</span></h4>
            <div className="group relative">
               <ShieldCheck className="w-4 h-4 text-mango-muted hover:text-mango-accent cursor-help" />
               <div className="absolute right-0 top-full mt-2 w-48 p-3 bg-black border border-white/10 rounded-xl text-[9px] text-mango-muted leading-relaxed opacity-0 group-hover:opacity-100 transition-opacity pointer-events-none z-50 shadow-2xl">
                  <span className="text-white font-bold block mb-1">DETECTION LOGIC</span>
                  Java detected via direct socket (no origin). Eaglercraft verified via HTTP origin header.
               </div>
            </div>
          </div>
          <div className="h-[250px] relative"><Pie data={platformData} options={{ maintainAspectRatio: false, plugins: { legend: { display: false } } }} /></div>
        </div>
        <div className="lg:col-span-2 bg-mango-card p-8 rounded-[2rem] border border-white/5 shadow-2xl">
          <h4 className="text-sm font-display font-black uppercase tracking-widest mb-8">Global <span className="text-mango-accent">Surface Map</span></h4>
          <div className="h-[350px]"><WorldMap data={stats.countries} /></div>
        </div>
        <div className="lg:col-span-3 bg-mango-card p-8 rounded-[2rem] border border-white/5 shadow-2xl">
          <h4 className="text-sm font-display font-black uppercase tracking-widest mb-8">Historical <span className="text-mango-accent">Trends</span></h4>
          <div className="h-[300px]"><Line data={trendData} options={chartOptions as any} /></div>
        </div>
      </section>
    </main>
  );
}

function StatCard({ title, val, sub, icon, color = "", loading = false }: any) {
  const displayVal = typeof val === 'number' ? val.toLocaleString() : val;
  
  return (
    <div className={`bg-mango-card p-6 rounded-2xl border border-white/5 shadow-xl ${color} transition-all duration-500`}>
       <p className="text-mango-muted text-[10px] font-bold uppercase tracking-widest mb-1 flex justify-between">
         {title} 
         {loading ? (
           <span className="flex gap-1 animate-pulse">
             <span className="w-1 h-1 bg-mango-accent rounded-full"></span>
             <span className="w-1 h-1 bg-mango-accent rounded-full delay-75"></span>
             <span className="w-1 h-1 bg-mango-accent rounded-full delay-150"></span>
           </span>
         ) : icon}
       </p>
       <h3 className="text-3xl font-display font-black text-white">
         {loading ? <span className="opacity-20">...</span> : (displayVal || '0')}
       </h3>
       <p className="text-[10px] text-mango-muted mt-2 font-bold uppercase tracking-tighter opacity-60">{sub}</p>
    </div>
  );
}
