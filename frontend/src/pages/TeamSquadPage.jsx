import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Trophy } from 'lucide-react';
import { PieChart, Pie, Cell, ResponsiveContainer, Tooltip } from 'recharts';
import { TeamAPI } from '../api/client';
import PlayerAvatar from '../components/PlayerAvatar';
import { RatingBadge } from '../components/RatingGauge';
import { formatInrLakhs, getPositionStyle } from '../utils/format';

const COLORS = ['#F97316', '#38BDF8', '#10B981'];

export default function TeamSquadPage() {
  const { id } = useParams();
  const [detail, setDetail] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    TeamAPI.get(id).then(setDetail).finally(() => setLoading(false));
  }, [id]);

  if (loading) return <div className="py-20 text-center text-slate-400">Loading franchise squad...</div>;
  if (!detail) return <div className="py-20 text-center text-red-400">Team not found.</div>;

  const { team, squad } = detail;
  const composition = [
    { name: 'Raiders', value: team.raidersCount },
    { name: 'Defenders', value: team.defendersCount },
    { name: 'All-Rounders', value: team.allRoundersCount },
  ].filter((c) => c.value > 0);

  return (
    <div className="space-y-6">
      <Link to="/teams" className="inline-flex items-center gap-1.5 text-sm text-sky-400 hover:underline">
        <ArrowLeft className="w-4 h-4" /> Back to All Franchises
      </Link>

      <div className="broadcast-card p-6 grid lg:grid-cols-12 gap-6 items-center">
        <div className="lg:col-span-8 flex items-center gap-4">
          <div
            className="w-20 h-20 rounded-2xl flex items-center justify-center font-display text-3xl font-extrabold text-white shrink-0 shadow-xl"
            style={{ background: `linear-gradient(135deg, ${team.primaryColor}, ${team.accentColor}99)` }}
          >
            {team.shortCode}
          </div>
          <div>
            <h1 className="font-display text-4xl font-extrabold uppercase tracking-wide">
              {team.teamName}
            </h1>
            <p className="text-sm text-slate-400">
              {team.city} • Owner: <b className="text-white">{team.ownerName}</b>
            </p>
            <div className="flex flex-wrap gap-3 mt-3 text-xs">
              <span className="px-3 py-1 rounded-lg bg-emerald-500/15 border border-emerald-500/35 text-emerald-300 font-bold">
                Remaining: {formatInrLakhs(team.remainingPurse)}
              </span>
              <span className="px-3 py-1 rounded-lg bg-orange-500/15 border border-orange-500/35 text-orange-300 font-bold">
                Spent: {formatInrLakhs(team.totalSpending)}
              </span>
              <span className="px-3 py-1 rounded-lg bg-sky-500/15 border border-sky-500/35 text-sky-300 font-bold">
                Avg Rating: {Number(team.averageSquadRating).toFixed(1)}
              </span>
            </div>
          </div>
        </div>

        <div className="lg:col-span-4 h-40">
          {composition.length > 0 ? (
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie data={composition} dataKey="value" nameKey="name" innerRadius={40} outerRadius={64} paddingAngle={3}>
                  {composition.map((_, i) => (
                    <Cell key={i} fill={COLORS[i % COLORS.length]} />
                  ))}
                </Pie>
                <Tooltip contentStyle={{ backgroundColor: '#070F22', borderColor: '#334155', borderRadius: '8px' }} />
              </PieChart>
            </ResponsiveContainer>
          ) : (
            <div className="h-full flex items-center justify-center text-xs text-slate-500 bg-navy-950/60 rounded-xl border border-slate-800">
              No players acquired yet
            </div>
          )}
        </div>
      </div>

      {/* Strongest / Weakest */}
      <div className="grid sm:grid-cols-2 gap-4 text-sm">
        <div className="broadcast-glass p-4 flex items-center gap-3">
          <Trophy className="w-6 h-6 text-amber-400" />
          <div>
            <div className="text-[11px] uppercase text-slate-400">Strongest Acquired Player</div>
            <div className="font-bold text-white">
              {team.strongestPlayerName
                ? `${team.strongestPlayerName} (${Number(team.strongestPlayerRating).toFixed(1)} OVR)`
                : 'None yet'}
            </div>
          </div>
        </div>
        <div className="broadcast-glass p-4">
          <div className="text-[11px] uppercase text-slate-400">Priority Squad Gap</div>
          <div className="font-bold text-orange-300">
            {team.weakestPosition.replace('_', ' ')} (Raiders {team.raidersCount}/{team.targetRaiders}, Defenders {team.defendersCount}/{team.targetDefenders}, All-Rounders {team.allRoundersCount}/{team.targetAllRounders})
          </div>
        </div>
      </div>

      {/* Squad Table */}
      <div className="broadcast-card overflow-x-auto">
        <table className="w-full text-sm text-left">
          <thead className="bg-navy-950/80 text-xs uppercase text-slate-400">
            <tr>
              <th className="px-4 py-3">Player</th>
              <th className="px-4 py-3">Position</th>
              <th className="px-4 py-3">Nationality</th>
              <th className="px-4 py-3 text-right">Rating</th>
              <th className="px-4 py-3">Tier</th>
              <th className="px-4 py-3 text-right">Purchase Price</th>
              <th className="px-4 py-3">Mode</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-800/70">
            {squad.length === 0 ? (
              <tr>
                <td colSpan={7} className="px-4 py-10 text-center text-slate-500">
                  No players bought yet. Enter the Live Auction Room to build this squad.
                </td>
              </tr>
            ) : (
              squad.map((m) => {
                const pos = getPositionStyle(m.position);
                return (
                  <tr key={m.squadId} className="hover:bg-navy-800/40">
                    <td className="px-4 py-3">
                      <Link to={`/players/${m.playerId}`} className="flex items-center gap-2.5 font-bold hover:text-sky-400">
                        <PlayerAvatar src={m.profileImageUrl} name={m.playerName} position={m.position} size="sm" />
                        {m.playerName}
                      </Link>
                    </td>
                    <td className="px-4 py-3">
                      <span className={`px-2 py-0.5 rounded border text-[10px] font-bold ${pos.badge}`}>
                        {pos.label}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-slate-300">{m.nationality}</td>
                    <td className="px-4 py-3 text-right font-bold text-amber-300">
                      {Number(m.overallRating).toFixed(1)}
                    </td>
                    <td className="px-4 py-3">
                      <RatingBadge score={m.overallRating} />
                    </td>
                    <td className="px-4 py-3 text-right font-extrabold text-emerald-300">
                      {formatInrLakhs(m.purchasePrice)}
                    </td>
                    <td className="px-4 py-3 text-xs">
                      <span className="px-2 py-0.5 rounded bg-slate-800 text-slate-300 font-semibold">
                        {m.acquisitionMode}
                      </span>
                    </td>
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

