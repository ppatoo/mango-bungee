'use client';

import dynamic from 'next/dynamic';

// Dynamically import to prevent SSR crash (react-simple-maps uses browser-only APIs)
const WorldMapInner = dynamic(() => import('./WorldMapInner'), { ssr: false, loading: () => (
  <div className="w-full h-full min-h-[300px] flex items-center justify-center text-[#555] text-sm">
    Loading map...
  </div>
)});

interface WorldMapProps {
  data: Record<string, number>;
}

export default function WorldMap({ data }: WorldMapProps) {
  return <WorldMapInner data={data} />;
}
