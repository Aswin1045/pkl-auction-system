import React from 'react';
import { Star } from 'lucide-react';
import { getProvenanceStyle, getRatingTier } from '../utils/format';

export function RatingGauge({ value = 0, size = 96, label = 'OVR' }) {
  const num = Math.max(0, Math.min(100, Number(value ?? 0)));
  const tier = getRatingTier(num);
  const stroke = size >= 110 ? 9 : 7;
  const radius = (size - stroke) / 2;
  const circumference = 2 * Math.PI * radius;
  const offset = circumference - (num / 100) * circumference;

  return (
    <div className="relative inline-flex items-center justify-center" style={{ width: size, height: size }}>
      <svg width={size} height={size} className="-rotate-90">
        <circle
          cx={size / 2}
          cy={size / 2}
          r={radius}
          fill="none"
          stroke="rgba(148,163,184,0.18)"
          strokeWidth={stroke}
        />
        <circle
          cx={size / 2}
          cy={size / 2}
          r={radius}
          fill="none"
          stroke={tier.color}
          strokeWidth={stroke}
          strokeDasharray={circumference}
          strokeDashoffset={offset}
          strokeLinecap="round"
          style={{ transition: 'stroke-dashoffset 0.6s ease' }}
        />
      </svg>
      <div className="absolute inset-0 flex flex-col items-center justify-center">
        <span className="font-display font-extrabold leading-none text-white" style={{ fontSize: size * 0.28 }}>
          {num.toFixed(0)}
        </span>
        <span className="text-[10px] font-bold uppercase tracking-wider text-slate-400 mt-0.5">
          {label}
        </span>
      </div>
    </div>
  );
}

export function StarRating({ value = 0 }) {
  const stars = Math.round((Math.max(0, Math.min(100, Number(value ?? 0))) / 100) * 5 * 2) / 2;
  return (
    <div className="inline-flex items-center gap-0.5" title={`${stars}/5 stars`}>
      {[1, 2, 3, 4, 5].map((i) => (
        <Star
          key={i}
          className={`w-3.5 h-3.5 ${
            i <= Math.round(stars) ? 'fill-amber-400 text-amber-400' : 'text-slate-600'
          }`}
        />
      ))}
    </div>
  );
}

export function RatingBar({ label, value = 0, color = '#38BDF8', suffix = '' }) {
  const pct = Math.max(0, Math.min(100, Number(value ?? 0)));
  return (
    <div className="space-y-1">
      <div className="flex items-center justify-between text-xs">
        <span className="text-slate-300 font-medium">{label}</span>
        <span className="font-bold text-white">
          {pct.toFixed(1)}
          {suffix}
        </span>
      </div>
      <div className="h-2 rounded-full bg-slate-800 overflow-hidden">
        <div
          className="h-full rounded-full transition-all duration-500"
          style={{ width: `${pct}%`, background: color }}
        />
      </div>
    </div>
  );
}

export function ProvenanceBadge({ source, className = '' }) {
  const style = getProvenanceStyle(source);
  return (
    <span
      className={`inline-flex items-center px-2 py-0.5 rounded-full border text-[10px] font-bold uppercase tracking-wider ${style.cls} ${className}`}
    >
      {style.label}
    </span>
  );
}

export function RatingBadge({ score }) {
  const tier = getRatingTier(score);
  return (
    <span
      className={`inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full border text-[11px] font-bold ${tier.bg} ${tier.text} ${tier.border}`}
    >
      {tier.label}
    </span>
  );
}

