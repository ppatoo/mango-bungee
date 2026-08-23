'use client';

import React from 'react';
import { ComposableMap, Geographies, Geography, ZoomableGroup } from 'react-simple-maps';
import { scaleLinear } from 'd3-scale';

// Raw GeoJSON is much more reliable for react-simple-maps without topojson package
const geoUrl = "https://raw.githubusercontent.com/datasets/geo-boundaries-world-110m/master/countries.geojson";

interface WorldMapProps {
  data: Record<string, number | { count: number; percent: string | number }>;
}

export default function WorldMapInner({ data }: WorldMapProps) {
  const getVal = (val: any) => typeof val === 'object' ? val.count : val;
  const rawValues = Object.values(data).map(getVal);
  const max = Math.max(...rawValues, 1);

  const colorScale = scaleLinear<string>()
    .domain([0, max])
    .range(["#1a1a1a", "#F5C518"]);

  return (
    <div className="w-full h-full min-h-[400px] animate-fade-in relative group/map overflow-hidden rounded-2xl bg-black/10 border border-white/5">
      <ComposableMap 
        projectionConfig={{ scale: 160 }}
        className="w-full h-full"
      >
        <ZoomableGroup center={[0, 0]} zoom={1} minZoom={1} maxZoom={8}>
          <Geographies geography={geoUrl}>
            {({ geographies }) =>
              geographies.map((geo) => {
                // Match by ISO_A3 or name which is standard in this dataset
                const isoA3 = geo.properties?.ISO_A3;
                const isoA2 = geo.properties?.ISO_A2;
                const name = geo.properties?.name;
                
                // Match with your data (which usually has ISO A2 codes like US, BR)
                const valueObj = data[isoA2] || data[isoA3] || data[name] || 0;
                const count = getVal(valueObj);
                
                return (
                  <Geography
                    key={geo.rsmKey}
                    geography={geo}
                    fill={count > 0 ? colorScale(count) : '#1a1a1a'}
                    stroke="#333"
                    strokeWidth={0.5}
                    style={{
                      default: { outline: 'none', transition: 'fill 300ms' },
                      hover: { fill: '#F5C518', outline: 'none', cursor: 'pointer' },
                      pressed: { outline: 'none' },
                    }}
                  />
                );
              })
            }
          </Geographies>
        </ZoomableGroup>
      </ComposableMap>
      
      {/* Legend Overlay */}
      <div className="absolute bottom-6 left-6 bg-black/80 backdrop-blur-md p-4 border border-white/10 rounded-2xl text-[9px] uppercase font-black tracking-widest text-mango-muted pointer-events-none shadow-2xl">
         <div className="flex items-center gap-3 mb-2">
            <span className="w-2.5 h-2.5 rounded-full bg-mango-accent shadow-[0_0_10px_rgba(245,197,24,0.5)]"></span> High Activity
         </div>
         <div className="flex items-center gap-3">
            <span className="w-2.5 h-2.5 rounded-full bg-[#1a1a1a] border border-white/5"></span> Zero Traffic
         </div>
      </div>
      
      {/* Controls Overlay */}
      <div className="absolute top-6 right-6 flex flex-col gap-2 opacity-0 group-hover/map:opacity-100 transition-opacity">
         <div className="bg-black/60 backdrop-blur-md p-2 border border-white/5 rounded-lg text-[8px] font-black uppercase text-mango-accent">
            Scroll to Zoom
         </div>
      </div>
    </div>
  );
}
