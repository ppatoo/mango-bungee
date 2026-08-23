'use client';

import { useState, useEffect } from 'react';
import useSWR from 'swr';
import { 
  Users, 
  BarChart2, 
  PieChart, 
  RefreshCw,
  TrendingUp,
  Activity
} from 'lucide-react';
import {
  Chart as ChartJS,
  CategoryScale,
  LinearScale,
  BarElement,
  ArcElement,
  Title,
  Tooltip,
  Legend,
} from 'chart.js';
import { Bar, Pie } from 'react-chartjs-2';

ChartJS.register(CategoryScale, LinearScale, BarElement, ArcElement, Title, Tooltip, Legend);

const fetcher = (url: string) => fetch(url).then((r) => r.json());

export default function RetentionPage() {
  const [mounted, setMounted] = useState(false);
  const { data, mutate, isValidating } = useSWR('/api/retention', fetcher, { refreshInterval: 30000 });

  useEffect(() => { setMounted(true); }, []);

  if (!mounted) return <div className="min-h-screen bg-mango-bg" />;

  const stats = data || { dau: 0, wau: 0, mau: 0, churn: 0, newPlayers: 0, returningPlayers: 0 };

  const activeUsersData = {
    labels: ['Daily (DAU)', 'Weekly (WAU)', 'Monthly (MAU)'],
    datasets: [{
      label: 'Active Users',
      data: [stats.dau, stats.wau, stats.mau],
      backgroundColor: ['#F5C518', '#D4AA14', '#F7D046'],
      borderRadius: 8,
    }]
  };

  const mixData = {
    labels: ['New Players', 'Returning'],
    datasets: [{
      data: [stats.newPlayers, stats.returningPlayers],
      backgroundColor: ['#F5C518', '#2a2a2a'],
      borderWidth: 0,
    }]
  };

  return (
    <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 animate-fade-in">
      {/* Title Section */}
      <div className="flex items-center justify-between mb-8">
        <div className="flex items-center gap-3">
          <Activity className="h-8 w-8 text-mango-accent" />
          <h1 className="text-3xl font-display font-black uppercase tracking-tight text-white">Player <span className="text-mango-accent">Retention</span></h1>
        </div>
        <button 
          onClick={() => mutate()}
          className="bg-white/5 hover:bg-white/10 p-2 rounded-full border border-white/10 transition-all active:scale-95"
        >
          <RefreshCw className={`w-5 h-5 text-mango-accent ${isValidating ? 'animate-spin' : ''}`} />
        </button>
      </div>

      {/* Metric Grid */}
      <section className="grid grid-cols-1 md:grid-cols-4 gap-6 mb-8">
        <MetricSmall label="Daily Active" value={stats.dau} icon={<Users className="w-4 h-4 text-mango-accent" />} />
        <MetricSmall label="Weekly Active" value={stats.wau} icon={<TrendingUp className="w-4 h-4 text-blue-400" />} />
        <MetricSmall label="New Joins" value={stats.newPlayers} icon={<BarChart2 className="w-4 h-4 text-green-400" />} />
        <MetricSmall label="Churn Rate" value={`${stats.churn}%`} icon={<ShieldAlert className="w-4 h-4 text-red-400" />} />
      </section>

      {/* Charts Grid */}
      <section className="grid grid-cols-1 lg:grid-cols-2 gap-8">
        <div className="bg-mango-card border border-white/5 p-8 rounded-[2rem] shadow-xl">
          <h2 className="text-lg font-display font-black mb-8 uppercase tracking-tight flex items-center gap-2">
            <BarChart2 className="text-mango-accent" /> Activity <span className="text-mango-accent">Spectrum</span>
          </h2>
          <div className="h-[350px]">
            <Bar 
              data={activeUsersData} 
              options={{ 
                maintainAspectRatio: false, 
                plugins: { legend: { display: false } },
                scales: {
                  y: { grid: { color: '#222' }, ticks: { color: '#666' } },
                  x: { grid: { display: false }, ticks: { color: '#666' } }
                }
              }} 
            />
          </div>
        </div>

        <div className="bg-mango-card border border-white/5 p-8 rounded-[2rem] shadow-xl flex flex-col items-center">
          <h2 className="text-lg font-display font-black mb-8 uppercase tracking-tight flex items-center gap-2 w-full">
            <PieChart className="text-mango-accent" /> Player <span className="text-mango-accent">Loyalty</span>
          </h2>
          <div className="h-[300px] w-full relative flex items-center justify-center">
            <Pie 
              data={mixData} 
              options={{ 
                maintainAspectRatio: false,
                plugins: { legend: { position: 'bottom', labels: { color: '#999', padding: 20, usePointStyle: true } } }
              }} 
            />
          </div>
          <div className="mt-8 text-center text-xs text-mango-muted font-bold uppercase tracking-widest leading-loose">
            Analysis of First-Time vs. Returning connections<br />
            <span className="opacity-40">Updates every 30 seconds</span>
          </div>
        </div>
      </section>
    </main>
  );
}

function MetricSmall({ label, value, icon }: { label: string; value: any; icon: React.ReactNode }) {
  return (
    <div className="bg-mango-card border border-white/5 p-6 rounded-2xl hover:border-mango-accent/30 transition-all group shadow-lg">
      <div className="flex items-center gap-2 mb-2">
        <div className="p-1.5 bg-white/5 rounded-lg group-hover:bg-mango-accent/10 transition-colors">{icon}</div>
        <span className="text-[10px] font-bold text-mango-muted uppercase tracking-widest">{label}</span>
      </div>
      <div className="text-2xl font-black text-white">{value?.toLocaleString() || 0}</div>
    </div>
  );
}

// Dummy icon for MetricSmall
function ShieldAlert({ className }: { className: string }) {
  return (
    <svg className={className} fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
      <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10zM12 8v4M12 16h.01" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}
