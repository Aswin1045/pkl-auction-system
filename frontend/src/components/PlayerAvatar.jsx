import React, { useState, useEffect } from 'react';
import { getInitials, getPositionStyle } from '../utils/format';

export default function PlayerAvatar({
  src,
  name,
  position,
  rating,
  size = 'md',
  className = '',
  showSourceTag = false,
}) {
  const [imgFailed, setImgFailed] = useState(false);

  useEffect(() => {
    setImgFailed(false);
  }, [src]);

  const pos = getPositionStyle(position);
  const sizeMap = {
    sm: 'w-11 h-11 text-sm',
    md: 'w-16 h-16 text-lg',
    lg: 'w-28 h-28 text-3xl',
    hero: 'w-full aspect-[4/5] max-h-[390px] text-6xl',
  };

  const hasPhoto = Boolean(src) && !imgFailed;

  return (
    <div
      className={`relative overflow-hidden rounded-2xl border border-slate-700/70 bg-gradient-to-br from-navy-800 via-navy-900 to-slate-950 flex items-center justify-center shrink-0 ${sizeMap[size] || sizeMap.md} ${className}`}
      style={{
        boxShadow: size === 'hero' ? `0 0 36px ${pos.accent}33` : undefined,
      }}
    >
      {hasPhoto ? (
        <img
          src={src}
          alt={name}
          loading="lazy"
          onError={() => setImgFailed(true)}
          className="w-full h-full object-cover object-top"
        />
      ) : (
        <div className="relative w-full h-full flex flex-col items-center justify-center select-none">
          <div
            className="absolute inset-0 opacity-20"
            style={{
              background: `radial-gradient(circle at 50% 30%, ${pos.accent}, transparent 70%)`,
            }}
          />
          <div
            className="relative font-display font-extrabold tracking-wider text-white drop-shadow-lg"
            style={{ textShadow: `0 2px 18px ${pos.accent}88` }}
          >
            {getInitials(name)}
          </div>
          {size === 'hero' && (
            <div className="relative mt-2 px-3 py-1 rounded-full bg-slate-950/70 border border-slate-700 text-[11px] uppercase tracking-widest text-slate-300">
              {pos.label} • Fallback Avatar
            </div>
          )}
        </div>
      )}

      {rating != null && size === 'hero' && (
        <div className="absolute bottom-3 left-3 right-3 flex items-center justify-between gap-2 px-3 py-2 rounded-xl bg-slate-950/80 backdrop-blur-md border border-slate-700/80">
          <span className="text-[11px] font-semibold uppercase tracking-wider text-slate-300">
            {hasPhoto ? 'Verified Portrait' : 'No Verified Photo'}
          </span>
          <span className="text-sm font-extrabold text-amber-300">
            {Number(rating).toFixed(1)} OVR
          </span>
        </div>
      )}

      {showSourceTag && (
        <span className="absolute top-2 right-2 px-2 py-0.5 rounded-md text-[10px] font-bold bg-black/70 text-slate-200 border border-white/10">
          {hasPhoto ? 'PHOTO' : 'AVATAR'}
        </span>
      )}
    </div>
  );
}

