import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Brain, Shield, Sparkles, Info, AlertTriangle } from 'lucide-react';
import {
  RadarChart,
  PolarGrid,
  PolarAngleAxis,
  Radar,
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
} from 'recharts';
import { AiAPI, PlayerAPI } from '../api/client';
import PlayerAvatar from '../components/PlayerAvatar';
import {
  ProvenanceBadge,
  RatingBadge,
  RatingBar,
  RatingGauge,
  StarRating,
} from '../components/RatingGauge';
import { formatInrLakhs, getPositionStyle } from '../utils/format';

export default function PlayerProfilePage() {
  const { id } = useParams();
  const [player, setPlayer] = useState(null);
  const [seasons, setSeasons] = useState([]);
  const [suitability, setSuitability] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    Promise.all([
      PlayerAPI.get(id),
      PlayerAPI.seasons(id).catch(() => []),
      AiAPI.teamSuitability(id).catch(() => null),
    ])
      .then(([p, sList, s]) => {
        setPlayer(p);
        setSeasons(sList || []);
        setSuitability(s);
      })
      .finally(() => setLoading(false));
  }, [id]);

  if (loading) return <div className="py-20 text-center text-slate-400">Loading player profile...</div>;
  if (!player) return <div className="py-20 text-center text-red-400">Player not found.</div>;

  const s = player.latestStats || {};
  const r = player.rating || {};
  const pred = player.prediction || {};
  const pos = getPositionStyle(player.position);

  const radarData = [
    { metric: 'Raid Rating', value: Number(r.raidRating ?? 0) },
    { metric: 'Defense Rating', value: Number(r.defenseRating ?? 0) },
    { metric: 'Consistency', value: Number(r.consistencyRating ?? 0) },
    { metric: 'Participation', value: Number(r.matchParticipationScore ?? 0) },
    { metric: 'Overall', value: Number(r.overallRating ?? 0) },
  ];

  const modelBreakdownData = Object.entries(pred.modelBreakdown || {}).map(([name, val]) => ({
    name: name.replace('Regressor', ''),
    price: Number(val),
  }));

  return (
    <div className="space-y-6">
      <Link to="/players" className="inline-flex items-center gap-1.5 text-sm text-sky-400 hover:underline">
        <ArrowLeft className="w-4 h-4" /> Back to Player Database
      </Link>

      {/* Hero Profile Card */}
      <div className="broadcast-card p-6 grid lg:grid-cols-12 gap-6 items-center">
        <div className="lg:col-span-3">
          <PlayerAvatar
            src={player.profileImageUrl}
            name={player.playerName}
            position={player.position}
            rating={r.overallRating}
            size="hero"
          />
          {player.imageSourceNote && (
            <div className="text-[10px] text-slate-500 mt-2 text-center">{player.imageSourceNote}</div>
          )}
        </div>

        <div className="lg:col-span-6 space-y-4">
          <div className="flex flex-wrap items-center gap-2">
            <span className={`px-2.5 py-0.5 rounded-full border text-xs font-bold ${pos.badge}`}>
              {pos.label}
            </span>
            <span className={`px-2.5 py-0.5 rounded-full border text-xs font-bold ${
              (player.nationalityType || (player.nationality && player.nationality.trim().toLowerCase() !== 'india' ? 'FOREIGN' : 'INDIAN')) === 'FOREIGN'
                ? 'bg-violet-500/20 border-violet-400/40 text-violet-200'
                : 'bg-emerald-500/15 border-emerald-500/35 text-emerald-300'
            }`}>
              {player.nationalityType || (player.nationality && player.nationality.trim().toLowerCase() !== 'india' ? 'FOREIGN' : 'INDIAN')}
            </span>
            <span className="px-2.5 py-0.5 rounded-full bg-slate-800 border border-slate-700 text-xs font-bold">
              Category {player.category}
            </span>
            <ProvenanceBadge source={player.dataSource} />
            <ProvenanceBadge source="STATISTICALLY_CALCULATED" />
          </div>

          <div>
            <h1 className="font-display text-4xl sm:text-5xl font-extrabold uppercase tracking-wide">
              {player.playerName}
            </h1>
            <p className="text-slate-400 text-sm mt-1">
              {player.age ? `${player.age} years • ` : ''}{player.nationality} • Team: <b className="text-white">{player.previousTeam}</b>
              {player.currentTeamName && (
                <> • Acquired By: <b className="text-emerald-400">{player.currentTeamName}</b></>
              )}
            </p>
            {player.profileSourceUrl && (
              <a
                href={player.profileSourceUrl}
                target="_blank"
                rel="noreferrer"
                className="text-xs text-sky-400 hover:underline mt-1 inline-block"
              >
                Official Roster Source ↗
              </a>
            )}
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 pt-2">
            <div className="p-3 rounded-xl bg-navy-950/70 border border-slate-800">
              <div className="text-[10px] uppercase text-slate-500">Base Price</div>
              <div className="font-display text-2xl font-bold text-white">{formatInrLakhs(player.basePrice)}</div>
            </div>
            <div className="p-3 rounded-xl bg-navy-950/70 border border-slate-800">
              <div className="text-[10px] uppercase text-slate-500">AI Est. Price</div>
              <div className="font-display text-2xl font-bold text-sky-400">{formatInrLakhs(pred.predictedPrice)}</div>
            </div>
            <div className="p-3 rounded-xl bg-navy-950/70 border border-slate-800">
              <div className="text-[10px] uppercase text-slate-500">Matches</div>
              <div className="font-display text-2xl font-bold text-white">{s.matchesPlayed ?? 0}</div>
            </div>
            <div className="p-3 rounded-xl bg-navy-950/70 border border-slate-800">
              <div className="text-[10px] uppercase text-slate-500">Status</div>
              <div className="font-display text-2xl font-bold text-orange-400">{player.status}</div>
            </div>
          </div>

          <div className="grid sm:grid-cols-2 gap-3 text-xs">
            <div className="p-3 rounded-xl bg-emerald-500/10 border border-emerald-500/30">
              <div className="font-bold text-emerald-300 uppercase mb-1">Strengths</div>
              <div className="text-slate-200">{player.strengths || 'Not specified'}</div>
            </div>
            <div className="p-3 rounded-xl bg-orange-500/10 border border-orange-500/30">
              <div className="font-bold text-orange-300 uppercase mb-1">Weaknesses / Risks</div>
              <div className="text-slate-200">{player.weaknesses || 'Not specified'}</div>
            </div>
          </div>
        </div>

        <div className="lg:col-span-3 broadcast-glass p-5 flex flex-col items-center text-center space-y-3">
          <RatingGauge value={r.overallRating} size={126} label="OVERALL" />
          <RatingBadge score={r.overallRating} />
          <StarRating value={r.overallRating} />
          <div className="w-full space-y-2 pt-2 text-left">
            <RatingBar label="Raiding Rating" value={r.raidRating} color="#F97316" />
            <RatingBar label="Defending Rating" value={r.defenseRating} color="#38BDF8" />
            <RatingBar label="Consistency" value={r.consistencyRating} color="#10B981" />
          </div>
          <div className="text-[10px] text-slate-400 pt-1">
            Availability: <b className="text-slate-200">{r.fitnessIndicator}</b>
          </div>
        </div>
      </div>

      {/* Transparency Formula Box */}
      <div className="broadcast-glass p-4 flex items-start gap-3 text-xs text-slate-300">
        <Info className="w-4 h-4 text-sky-400 shrink-0 mt-0.5" />
        <div>
          <span className="font-bold text-white">Rating Calculation Breakdown: </span>
          {r.calculationBreakdown}
          {player.notes && <div className="text-slate-400 mt-1">Provenance note: {player.notes}</div>}
        </div>
      </div>

      {/* Stats + Radar */}
      <div className="grid lg:grid-cols-12 gap-5">
        <div className="lg:col-span-7 broadcast-card p-5 space-y-4">
          <h2 className="font-bold text-base">Detailed Career Statistics ({s.season})</h2>
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-sm">
            {[
              ['Total Raid Pts', s.totalRaidPoints, 'text-orange-300'],
              ['Total Tackle Pts', s.totalTacklePoints, 'text-sky-300'],
              ['Successful Raids', s.successfulRaids, 'text-white'],
              ['Unsuccessful Raids', s.unsuccessfulRaids, 'text-slate-400'],
              ['Successful Tackles', s.successfulTackles, 'text-white'],
              ['Super Raids', s.superRaids, 'text-amber-300'],
              ['Super Tackles', s.superTackles, 'text-emerald-300'],
              ['Raid Success %', `${s.raidSuccessRate ?? 0}%`, 'text-orange-300'],
              ['Tackle Success %', `${s.tackleSuccessRate ?? 0}%`, 'text-sky-300'],
              ['Avg Raid Pts/Mat', s.averageRaidPoints, 'text-white'],
              ['Avg Tackle Pts/Mat', s.averageTacklePoints, 'text-white'],
              ['Consistency Input', s.consistencyInput, 'text-emerald-300'],
            ].map(([label, val, cls]) => (
              <div key={label} className="p-3 rounded-xl bg-navy-950/70 border border-slate-800">
                <div className="text-[11px] text-slate-400">{label}</div>
                <div className={`font-display text-2xl font-bold mt-0.5 ${cls}`}>{val ?? 0}</div>
              </div>
            ))}
          </div>
        </div>

        <div className="lg:col-span-5 broadcast-card p-5">
          <h2 className="font-bold text-base mb-2">Performance Profile Radar</h2>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <RadarChart data={radarData}>
                <PolarGrid stroke="#334155" />
                <PolarAngleAxis dataKey="metric" stroke="#94A3B8" fontSize={11} />
                <Radar dataKey="value" stroke="#38BDF8" fill="#38BDF8" fillOpacity={0.3} />
              </RadarChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      {/* Season History Table */}
      {seasons.length > 0 && (
        <div className="broadcast-card p-5 space-y-3">
          <h2 className="font-bold text-base">Season-by-Season Team History</h2>
          <div className="overflow-x-auto">
            <table className="w-full text-xs text-left">
              <thead className="bg-navy-950/70 uppercase text-slate-400">
                <tr>
                  <th className="px-3 py-2">Season</th>
                  <th className="px-3 py-2">Team</th>
                  <th className="px-3 py-2">Category</th>
                  <th className="px-3 py-2">Position</th>
                  <th className="px-3 py-2 text-right">Auction Price</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800/70">
                {seasons.map((se, idx) => (
                  <tr key={idx}>
                    <td className="px-3 py-2 font-bold text-white">{se.season}</td>
                    <td className="px-3 py-2 text-sky-300 font-semibold">{se.teamName}</td>
                    <td className="px-3 py-2">
                      <span className={`px-2 py-0.5 rounded text-[10px] font-bold ${
                        se.rosterCategory === 'ACTIVE_SQUAD'
                          ? 'bg-emerald-500/20 text-emerald-300'
                          : 'bg-slate-700/60 text-slate-300'
                      }`}>
                        {se.rosterCategory}
                      </span>
                    </td>
                    <td className="px-3 py-2">{se.position}</td>
                    <td className="px-3 py-2 text-right text-amber-300 font-bold">
                      {se.soldPrice ? formatInrLakhs(se.soldPrice) : '—'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* ML Prediction + AI Team Suitability */}
      <div className="grid lg:grid-cols-12 gap-5">
        <div className="lg:col-span-6 broadcast-card p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="font-bold text-base flex items-center gap-2">
              <Brain className="w-4 h-4 text-violet-400" /> ML Price & Performance Forecast
            </h2>
            <ProvenanceBadge source="AI_PREDICTED" />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div className="p-3 rounded-xl bg-navy-950/80 border border-violet-500/30">
              <div className="text-[11px] text-slate-400">Predicted Value</div>
              <div className="font-display text-3xl font-extrabold text-violet-300">
                {formatInrLakhs(pred.predictedPrice)}
              </div>
              <div className="text-[11px] text-slate-400">
                Range: {formatInrLakhs(pred.priceRangeLow)} – {formatInrLakhs(pred.priceRangeHigh)}
              </div>
            </div>
            <div className="p-3 rounded-xl bg-navy-950/80 border border-slate-800">
              <div className="text-[11px] text-slate-400">Projected Season Output (22 mat)</div>
              <div className="text-sm font-bold text-orange-300 mt-1">
                {pred.expectedRaidPointsSeason ?? 0} Raid Pts
              </div>
              <div className="text-sm font-bold text-sky-300">
                {pred.expectedTacklePointsSeason ?? 0} Tackle Pts
              </div>
              <div className="text-[11px] text-emerald-300 mt-0.5">
                Tier: {pred.performanceCategory || 'Good'}
              </div>
            </div>
          </div>

          {modelBreakdownData.length > 0 && (
            <div className="h-44">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={modelBreakdownData}>
                  <XAxis dataKey="name" stroke="#94A3B8" fontSize={11} />
                  <YAxis stroke="#94A3B8" fontSize={11} />
                  <Tooltip
                    contentStyle={{ backgroundColor: '#070F22', borderColor: '#334155', borderRadius: '10px' }}
                  />
                  <Bar dataKey="price" name="Est. (₹L)" fill="#8B5CF6" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}

          {pred.dataHonestyNotice && (
            <div className="flex items-start gap-2 p-2.5 rounded-lg bg-amber-500/10 border border-amber-500/30 text-[11px] text-amber-200">
              <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{pred.dataHonestyNotice}</span>
            </div>
          )}
        </div>

        <div className="lg:col-span-6 broadcast-card p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="font-bold text-base flex items-center gap-2">
              <Sparkles className="w-4 h-4 text-sky-400" /> AI Team Suitability Rankings
            </h2>
            <ProvenanceBadge source="AI_RECOMMENDATION" />
          </div>
          <p className="text-[11px] text-slate-400">
            Advisory fit score only — does <b>not</b> determine the real auction winner.
          </p>
          <div className="space-y-2.5 max-h-72 overflow-y-auto pr-1">
            {suitability?.rankings?.slice(0, 6).map((item, idx) => (
              <div
                key={item.teamId}
                className="p-3 rounded-xl bg-navy-950/75 border border-slate-800 flex items-center justify-between gap-3"
              >
                <div className="min-w-0">
                  <div className="flex items-center gap-2">
                    <span className="text-xs font-extrabold text-slate-500">#{idx + 1}</span>
                    <Shield className="w-3.5 h-3.5 text-sky-400" />
                    <span className="font-bold text-sm truncate">{item.teamName}</span>
                  </div>
                  <div className="text-[11px] text-slate-400 mt-0.5">
                    Need: <b className="text-white">{item.positionNeed}</b> • Budget:{' '}
                    <b className="text-white">{item.budgetFit}</b> • Balance:{' '}
                    <b className="text-white">{item.squadBalanceFit}</b>
                  </div>
                </div>
                <div className="text-right shrink-0">
                  <div className="font-display text-2xl font-extrabold text-sky-400 leading-none">
                    {Number(item.suitabilityScore).toFixed(0)}
                  </div>
                  <div className="text-[10px] text-slate-500">/100</div>
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}

