export function formatInrLakhs(value) {
  const num = Number(value ?? 0);
  if (Number.isNaN(num)) return '₹0L';
  if (num >= 100) {
    return `₹${(num / 100).toFixed(2)} Cr`;
  }
  return `₹${num % 1 === 0 ? num.toFixed(0) : num.toFixed(2)} L`;
}

export function getRatingTier(score) {
  const s = Number(score ?? 0);
  if (s >= 90) return { label: 'Elite', color: '#FACC15', bg: 'bg-amber-500/20', text: 'text-amber-300', border: 'border-amber-400/50' };
  if (s >= 80) return { label: 'Excellent', color: '#38BDF8', bg: 'bg-sky-500/20', text: 'text-sky-300', border: 'border-sky-400/50' };
  if (s >= 70) return { label: 'Good', color: '#10B981', bg: 'bg-emerald-500/20', text: 'text-emerald-300', border: 'border-emerald-400/50' };
  if (s >= 60) return { label: 'Average', color: '#F97316', bg: 'bg-orange-500/20', text: 'text-orange-300', border: 'border-orange-400/50' };
  return { label: 'Developing', color: '#94A3B8', bg: 'bg-slate-500/20', text: 'text-slate-300', border: 'border-slate-500/50' };
}

export function getPositionStyle(position) {
  switch (position) {
    case 'RAIDER':
      return { label: 'Raider', badge: 'bg-orange-500/20 text-orange-300 border-orange-500/40', accent: '#F97316' };
    case 'DEFENDER':
      return { label: 'Defender', badge: 'bg-sky-500/20 text-sky-300 border-sky-500/40', accent: '#38BDF8' };
    case 'ALL_ROUNDER':
      return { label: 'All-Rounder', badge: 'bg-emerald-500/20 text-emerald-300 border-emerald-500/40', accent: '#10B981' };
    default:
      return { label: position || 'Player', badge: 'bg-slate-500/20 text-slate-300 border-slate-500/40', accent: '#94A3B8' };
  }
}

export function getProvenanceStyle(source) {
  switch (source) {
    case 'OFFICIALLY_SOURCED':
      return { label: 'Officially Sourced', cls: 'bg-emerald-500/15 text-emerald-300 border-emerald-500/35' };
    case 'STATISTICALLY_CALCULATED':
      return { label: 'Statistically Calculated', cls: 'bg-sky-500/15 text-sky-300 border-sky-500/35' };
    case 'AI_PREDICTED':
      return { label: 'AI Predicted', cls: 'bg-violet-500/15 text-violet-300 border-violet-500/35' };
    case 'AI_RECOMMENDATION':
      return { label: 'AI Recommendation', cls: 'bg-indigo-500/15 text-indigo-300 border-indigo-500/35' };
    case 'KAGGLE_IMPORT':
      return { label: 'Kaggle Import', cls: 'bg-cyan-500/15 text-cyan-300 border-cyan-500/35' };
    default:
      return { label: 'Demonstration Data', cls: 'bg-amber-500/15 text-amber-300 border-amber-500/35' };
  }
}

export function getInitials(name = '') {
  return name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((n) => n[0]?.toUpperCase() || '')
    .join('');
}

