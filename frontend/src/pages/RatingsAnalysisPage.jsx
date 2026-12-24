import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { BarChart3, Info } from 'lucide-react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer } from 'recharts';
import { PlayerAPI, RatingAPI } from '../api/client';
import { ProvenanceBadge, RatingBadge } from '../components/RatingGauge';
import { getPositionStyle } from '../utils/format';

export default function RatingsAnalysisPage() {
  const [players, setPlayers] = useState([]);
  const [config, setConfig] = useState(null);
  const [positionFilter, setPositionFilter] = useState('ALL');

  useEffect(() => {
    PlayerAPI.list({ sortBy: 'rating', sortDir: 'desc' }).then(setPlayers);
    RatingAPI.getConfig().then(setConfig);
  }, []);

  const filtered =
    positionFilter === 'ALL' ? players : players.filter((p) => p.position === positionFilter);

  const chartData = filtered.slice(0, 12).map((p) => ({
    name: p.playerName.split(' ')[0],
    overall: Number(p.rating?.overallRating ?? 0),
    raid: Number(p.rating?.raidRating ?? 0),
    defense: Number(p.rating?.defenseRating ?? 0),
  }));

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="font-display text-3xl sm:text-4xl font-extrabold uppercase tracking-wide flex items-center gap-2">
            <BarChart3 className="w-8 h-8 text-sky-400" /> Player Rating Analysis
          </h1>
          <p className="text-sm text-slate-400">
            Position-specific normalized ratings out of 100 — Raiders, Defenders & All-Rounders evaluated independently
          </p>
        </div>
        <select
          className="input-dark !w-auto"
          value={positionFilter}
          onChange={(e) => setPositionFilter(e.target.value)}
        >
          <option value="ALL">All Positions</option>
          <option value="RAIDER">Raiders Only</option>
          <option value="DEFENDER">Defenders Only</option>
          <option value="ALL_ROUNDER">All-Rounders Only</option>
        </select>
      </div>

      {/* Active Weights Summary */}
      {config && (
        <div className="grid md:grid-cols-3 gap-4 text-xs">
          <div className="broadcast-glass p-4 space-y-1">
            <div className="font-bold text-orange-300 uppercase">Raider Formula</div>
            <div>
              Raid SR: <b>{config.raiderRaidSrWeight}%</b> • Avg Raid: <b>{config.raiderAvgRaidWeight}%</b> • Total: <b>{config.raiderTotalRaidWeight}%</b> • Consistency: <b>{config.raiderConsistencyWeight}%</b> • Matches: <b>{config.raiderMatchesWeight}%</b>
            </div>
          </div>
          <div className="broadcast-glass p-4 space-y-1">
            <div className="font-bold text-sky-300 uppercase">Defender Formula</div>
            <div>
              Tackle SR: <b>{config.defenderTackleSrWeight}%</b> • Avg Tackle: <b>{config.defenderAvgTackleWeight}%</b> • Total: <b>{config.defenderTotalTackleWeight}%</b> • Consistency: <b>{config.defenderConsistencyWeight}%</b> • Matches: <b>{config.defenderMatchesWeight}%</b>
            </div>
          </div>
          <div className="broadcast-glass p-4 space-y-1">
            <div className="font-bold text-emerald-300 uppercase">All-Rounder Formula</div>
            <div>
              Raid: <b>{config.allrounderRaidWeight}%</b> • Defense: <b>{config.allrounderDefenseWeight}%</b> • Consistency: <b>{config.allrounderConsistencyWeight}%</b> • Matches: <b>{config.allrounderMatchesWeight}%</b>
            </div>
          </div>
        </div>
      )}

      {/* Comparison Chart */}
      <div className="broadcast-card p-5">
        <div className="flex items-center justify-between mb-3">
          <h2 className="font-bold text-base">Top Rated Comparison Chart</h2>
          <ProvenanceBadge source="STATISTICALLY_CALCULATED" />
        </div>
        <div className="h-72">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={chartData}>
              <XAxis dataKey="name" stroke="#94A3B8" fontSize={12} />
              <YAxis domain={[0, 100]} stroke="#94A3B8" fontSize={12} />
              <Tooltip contentStyle={{ backgroundColor: '#070F22', borderColor: '#334155', borderRadius: '10px' }} />
              <Bar dataKey="overall" name="Overall" fill="#FACC15" radius={[5, 5, 0, 0]} />
              <Bar dataKey="raid" name="Raiding" fill="#F97316" radius={[5, 5, 0, 0]} />
              <Bar dataKey="defense" name="Defense" fill="#38BDF8" radius={[5, 5, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>

      {/* Rankings Table */}
      <div className="broadcast-card overflow-x-auto">
        <table className="w-full text-sm text-left">
          <thead className="bg-navy-950/80 text-xs uppercase text-slate-400">
            <tr>
              <th className="px-4 py-3">Rank</th>
              <th className="px-4 py-3">Player</th>
              <th className="px-4 py-3">Position</th>
              <th className="px-4 py-3 text-right">Overall</th>
              <th className="px-4 py-3 text-right">Raid</th>
              <th className="px-4 py-3 text-right">Defense</th>
              <th className="px-4 py-3 text-right">Consistency</th>
              <th className="px-4 py-3">Tier</th>
              <th className="px-4 py-3">Source</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-800/70">
            {filtered.map((p, i) => {
              const pos = getPositionStyle(p.position);
              return (
                <tr key={p.id} className="hover:bg-navy-800/40">
                  <td className="px-4 py-3 font-bold text-slate-500">#{i + 1}</td>
                  <td className="px-4 py-3">
                    <Link to={`/players/${p.id}`} className="font-bold text-white hover:text-sky-400">
                      {p.playerName}
                    </Link>
                  </td>
                  <td className="px-4 py-3">
                    <span className={`px-2 py-0.5 rounded border text-[10px] font-bold ${pos.badge}`}>
                      {pos.label}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-right font-extrabold text-amber-300">
                    {Number(p.rating?.overallRating ?? 0).toFixed(1)}
                  </td>
                  <td className="px-4 py-3 text-right text-orange-300">
                    {Number(p.rating?.raidRating ?? 0).toFixed(1)}
                  </td>
                  <td className="px-4 py-3 text-right text-sky-300">
                    {Number(p.rating?.defenseRating ?? 0).toFixed(1)}
                  </td>
                  <td className="px-4 py-3 text-right text-emerald-300">
                    {Number(p.rating?.consistencyRating ?? 0).toFixed(1)}
                  </td>
                  <td className="px-4 py-3">
                    <RatingBadge score={p.rating?.overallRating} />
                  </td>
                  <td className="px-4 py-3">
                    <ProvenanceBadge source={p.dataSource} />
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>

      <div className="flex items-start gap-2 text-xs text-slate-400">
        <Info className="w-4 h-4 shrink-0 mt-0.5 text-sky-400" />
        <span>
          Presentation tiers (90–100 Elite, 80–89 Excellent, 70–79 Good, 60–69 Average, &lt;60 Developing)
          are platform analytics categories, not official PKL classifications.
        </span>
      </div>
    </div>
  );
}

