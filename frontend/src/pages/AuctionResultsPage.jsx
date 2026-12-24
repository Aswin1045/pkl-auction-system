import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Trophy } from 'lucide-react';
import { AuctionAPI } from '../api/client';
import PlayerAvatar from '../components/PlayerAvatar';
import { formatInrLakhs, getPositionStyle } from '../utils/format';

export default function AuctionResultsPage() {
  const [results, setResults] = useState([]);
  const [filter, setFilter] = useState('ALL');

  useEffect(() => {
    AuctionAPI.results().then(setResults).catch(() => {});
  }, []);

  const filtered = filter === 'ALL' ? results : results.filter((r) => r.outcome === filter);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="font-display text-3xl sm:text-4xl font-extrabold uppercase tracking-wide flex items-center gap-2">
            <Trophy className="w-8 h-8 text-amber-400" /> Auction Results
          </h1>
          <p className="text-sm text-slate-400">
            Final Sold & Unsold declarations clearly distinguishing Real Auction winners from AI Draft assignments
          </p>
        </div>
        <select className="input-dark !w-auto" value={filter} onChange={(e) => setFilter(e.target.value)}>
          <option value="ALL">All Outcomes</option>
          <option value="SOLD">Sold Only</option>
          <option value="UNSOLD">Unsold Only</option>
        </select>
      </div>

      <div className="broadcast-card overflow-x-auto">
        <table className="w-full text-sm text-left">
          <thead className="bg-navy-950/80 text-xs uppercase text-slate-400">
            <tr>
              <th className="px-4 py-3">Player</th>
              <th className="px-4 py-3">Position</th>
              <th className="px-4 py-3">Outcome</th>
              <th className="px-4 py-3">Winning Team</th>
              <th className="px-4 py-3 text-right">Final Price</th>
              <th className="px-4 py-3">Decision Mode</th>
              <th className="px-4 py-3">Notes</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-800/70">
            {filtered.length === 0 ? (
              <tr>
                <td colSpan={7} className="px-4 py-12 text-center text-slate-500">
                  No auction results declared yet. Complete a lot in the Live Auction Room.
                </td>
              </tr>
            ) : (
              filtered.map((r) => {
                const pos = getPositionStyle(r.position);
                return (
                  <tr key={r.id} className="hover:bg-navy-800/40">
                    <td className="px-4 py-3">
                      <Link to={`/players/${r.playerId}`} className="flex items-center gap-2.5 font-bold hover:text-sky-400">
                        <PlayerAvatar src={r.profileImageUrl} name={r.playerName} position={r.position} size="sm" />
                        {r.playerName}
                      </Link>
                    </td>
                    <td className="px-4 py-3">
                      <span className={`px-2 py-0.5 rounded border text-[10px] font-bold ${pos.badge}`}>
                        {pos.label}
                      </span>
                    </td>
                    <td className="px-4 py-3">
                      <span
                        className={`px-2.5 py-0.5 rounded-full text-[11px] font-extrabold ${
                          r.outcome === 'SOLD'
                            ? 'bg-emerald-500/20 text-emerald-300'
                            : 'bg-red-500/20 text-red-300'
                        }`}
                      >
                        {r.outcome}
                      </span>
                    </td>
                    <td className="px-4 py-3 font-semibold text-white">
                      {r.winningTeamName || '—'}
                    </td>
                    <td className="px-4 py-3 text-right font-extrabold text-amber-300">
                      {r.outcome === 'SOLD' ? formatInrLakhs(r.finalPrice) : '—'}
                    </td>
                    <td className="px-4 py-3">
                      <span
                        className={`px-2 py-0.5 rounded text-[10px] font-bold ${
                          r.decisionMode === 'AI_DRAFT'
                            ? 'bg-violet-500/20 text-violet-300'
                            : 'bg-sky-500/20 text-sky-300'
                        }`}
                      >
                        {r.decisionMode}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-xs text-slate-400">{r.notes}</td>
                  </tr>
                );
              })
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}

