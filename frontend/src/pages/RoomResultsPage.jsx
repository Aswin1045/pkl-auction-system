import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  Trophy,
  Award,
  AlertTriangle,
  ChevronDown,
  ChevronUp,
  ArrowLeft,
  Sparkles,
} from 'lucide-react';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
  ScatterChart,
  Scatter,
  ZAxis,
} from 'recharts';
import { RoomAPI } from '../api/client';
import PlayerAvatar from '../components/PlayerAvatar';
import { RatingBadge } from '../components/RatingGauge';
import { formatInrLakhs, getPositionStyle } from '../utils/format';

export default function RoomResultsPage() {
  const { code } = useParams();
  const roomCode = (code || '').toUpperCase();
  const [evalData, setEvalData] = useState(null);
  const [validation, setValidation] = useState([]);
  const [expandedTeam, setExpandedTeam] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      RoomAPI.evaluate(roomCode),
      RoomAPI.squadValidation(roomCode).catch(() => []),
    ])
      .then(([res, val]) => {
        setEvalData(res);
        setValidation(val || []);
        if (res?.winnerTeam) setExpandedTeam(res.winnerTeam.teamId);
      })
      .finally(() => setLoading(false));
  }, [roomCode]);

  if (loading) {
    return <div className="py-20 text-center text-slate-400">Evaluating all 12 PKL squads with AI...</div>;
  }
  if (!evalData) {
    return <div className="py-20 text-center text-red-400">Evaluation data unavailable.</div>;
  }

  const { winnerTeam, runnerUpTeam, thirdPlaceTeam, rankings } = evalData;

  const strengthChart = rankings.map((t) => ({
    code: t.shortCode,
    overall: Number(t.overallTeamRating),
    raid: Number(t.raiderRating),
    defense: Number(t.defenderRating),
    balance: Number(t.squadBalanceScore),
  }));

  const spendScatter = rankings
    .filter((t) => t.playersPurchased > 0)
    .map((t) => ({
      name: t.teamName,
      spent: Number(t.totalSpending),
      rating: Number(t.overallTeamRating),
      players: t.playersPurchased,
    }));

  const podium = [
    { item: runnerUpTeam, place: '2nd', border: 'border-slate-400/60', text: 'text-slate-200', bg: 'bg-slate-500/10' },
    { item: winnerTeam, place: '1st — AI WINNER', border: 'border-amber-400', text: 'text-amber-300', bg: 'bg-amber-500/15 shadow-glowOrange' },
    { item: thirdPlaceTeam, place: '3rd', border: 'border-orange-500/50', text: 'text-orange-300', bg: 'bg-orange-500/10' },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <Link to={`/rooms/${roomCode}`} className="inline-flex items-center gap-1 text-xs text-sky-400 hover:underline mb-1">
            <ArrowLeft className="w-3.5 h-3.5" /> Back to Room {roomCode}
          </Link>
          <h1 className="font-display text-4xl sm:text-5xl font-extrabold uppercase tracking-wide flex items-center gap-2">
            <Trophy className="w-9 h-9 text-amber-400" /> Final Auction Results & AI Rankings
          </h1>
          <p className="text-sm text-slate-400">
            {evalData.roomName} • Initial Purse: <b>{formatInrLakhs(evalData.initialPurse)}</b> (₹5,00,00,000 baseline)
          </p>
        </div>
        <Link to="/play" className="btn-primary text-xs">
          Start New Auction
        </Link>
      </div>

      {/* Advisory Distinction Notice */}
      <div className="p-3.5 rounded-xl bg-sky-500/10 border border-sky-500/35 text-xs text-sky-200 flex items-start gap-2">
        <Sparkles className="w-4 h-4 shrink-0 mt-0.5 text-sky-400" />
        <div>
          <b>{evalData.headlineExplanation}</b>
          <div className="text-slate-300 mt-1">{evalData.disclaimer}</div>
        </div>
      </div>

      {/* Podium */}
      <div className="grid md:grid-cols-3 gap-4 items-end">
        {podium.map(({ item, place, border, text, bg }) => (
          <div
            key={place}
            className={`broadcast-card p-5 text-center space-y-3 border-2 ${border} ${bg} ${
              place.startsWith('1st') ? 'md:pb-8' : ''
            }`}
          >
            <div className={`text-xs font-extrabold uppercase tracking-[0.18em] ${text}`}>{place}</div>
            {item ? (
              <>
                <div
                  className="w-16 h-16 mx-auto rounded-2xl flex items-center justify-center font-display text-2xl font-extrabold text-white shadow-lg"
                  style={{ background: `linear-gradient(135deg, ${item.primaryColor}, ${item.accentColor}aa)` }}
                >
                  {item.shortCode}
                </div>
                <div className="font-display text-2xl font-extrabold uppercase text-white">{item.teamName}</div>
                <div className={`font-display text-5xl font-extrabold leading-none ${text}`}>
                  {Number(item.overallTeamRating).toFixed(1)}
                  <span className="text-base text-slate-400 font-sans"> /100</span>
                </div>
                <div className="text-xs text-slate-300">
                  {item.playersPurchased} players • Spent <b>{formatInrLakhs(item.totalSpending)}</b> • Left{' '}
                  <b className="text-emerald-300">{formatInrLakhs(item.remainingPurse)}</b>
                </div>
                {!item.squadComplete && (
                  <div className="inline-flex items-center gap-1 px-2 py-0.5 rounded bg-amber-500/20 text-amber-300 text-[10px] font-bold">
                    <AlertTriangle className="w-3 h-3" /> Incomplete Squad
                  </div>
                )}
              </>
            ) : (
              <div className="py-6 text-xs text-slate-500">No players purchased</div>
            )}
          </div>
        ))}
      </div>

      {/* Individual Highlights */}
      <div className="grid sm:grid-cols-3 gap-4">
        {[
          { label: 'Strongest Raider Overall', p: evalData.strongestRaiderOverall, color: 'text-orange-300' },
          { label: 'Strongest Defender Overall', p: evalData.strongestDefenderOverall, color: 'text-sky-300' },
          { label: 'Best-Value Purchase', p: evalData.bestValuePurchaseOverall, color: 'text-emerald-300' },
        ].map(({ label, p, color }) => (
          <div key={label} className="broadcast-card p-4 flex items-center gap-3">
            <Award className={`w-7 h-7 shrink-0 ${color}`} />
            {p ? (
              <div className="min-w-0">
                <div className="text-[10px] uppercase text-slate-400 font-bold">{label}</div>
                <div className="font-bold text-sm truncate text-white">{p.playerName}</div>
                <div className="text-xs text-slate-300">
                  {Number(p.overallRating).toFixed(1)} OVR • {formatInrLakhs(p.purchasePrice)}
                </div>
              </div>
            ) : (
              <div className="text-xs text-slate-500">{label}: —</div>
            )}
          </div>
        ))}
      </div>

      {/* Interactive Comparison Charts */}
      <div className="grid lg:grid-cols-12 gap-5">
        <div className="lg:col-span-7 broadcast-card p-5">
          <h2 className="font-bold text-base mb-3">All 12 Teams Strength Comparison</h2>
          <div className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={strengthChart}>
                <XAxis dataKey="code" stroke="#94A3B8" fontSize={11} />
                <YAxis domain={[0, 100]} stroke="#94A3B8" fontSize={11} />
                <Tooltip contentStyle={{ backgroundColor: '#070F22', borderColor: '#334155', borderRadius: '10px' }} />
                <Bar dataKey="overall" name="Team Score" fill="#FACC15" radius={[4, 4, 0, 0]} />
                <Bar dataKey="raid" name="Raider" fill="#F97316" radius={[4, 4, 0, 0]} />
                <Bar dataKey="defense" name="Defender" fill="#38BDF8" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="lg:col-span-5 broadcast-card p-5">
          <h2 className="font-bold text-base mb-3">Spending (₹L) vs AI Team Rating</h2>
          <div className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <ScatterChart>
                <XAxis type="number" dataKey="spent" name="Spent (L)" stroke="#94A3B8" fontSize={11} />
                <YAxis type="number" dataKey="rating" name="Rating" domain={[0, 100]} stroke="#94A3B8" fontSize={11} />
                <ZAxis type="number" dataKey="players" range={[80, 260]} />
                <Tooltip
                  cursor={{ strokeDasharray: '3 3' }}
                  contentStyle={{ backgroundColor: '#070F22', borderColor: '#334155', borderRadius: '10px' }}
                />
                <Scatter name="Teams" data={spendScatter} fill="#38BDF8" />
              </ScatterChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      {/* Official Squad Rules Validation Report (All 12 Teams) */}
      {validation.length > 0 && (
        <div className="broadcast-card p-5 space-y-3 border-sky-500/30">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="font-bold text-base">Official PKL Squad Rules Validation Report (All 12 Teams)</h2>
            <span className="text-xs text-slate-400">
              Rules: <b>{validation[0].minSquadSize}–{validation[0].maxSquadSize}</b> total players •{' '}
              <b>{validation[0].minForeignPlayers}–{validation[0].maxForeignPlayers}</b> foreign players
            </span>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-xs text-left">
              <thead className="bg-navy-950/80 uppercase text-slate-400">
                <tr>
                  <th className="px-3 py-2">Franchise</th>
                  <th className="px-3 py-2 text-center">Total / 25</th>
                  <th className="px-3 py-2 text-center">Foreign / 4</th>
                  <th className="px-3 py-2 text-center">Indian</th>
                  <th className="px-3 py-2 text-center">Slots Left</th>
                  <th className="px-3 py-2">Status</th>
                  <th className="px-3 py-2">Missing Requirements</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800/70">
                {validation.map((v) => (
                  <tr key={v.teamName}>
                    <td className="px-3 py-2 font-bold text-white">{v.teamName}</td>
                    <td className="px-3 py-2 text-center">{v.totalPlayers} / {v.maxSquadSize}</td>
                    <td className="px-3 py-2 text-center text-violet-300">{v.foreignPlayers} / {v.maxForeignPlayers}</td>
                    <td className="px-3 py-2 text-center text-sky-300">{v.indianPlayers}</td>
                    <td className="px-3 py-2 text-center text-slate-300">{v.remainingSlots}</td>
                    <td className="px-3 py-2">
                      <span className={`px-2 py-0.5 rounded-full text-[10px] font-extrabold ${
                        v.valid ? 'bg-emerald-500/20 text-emerald-300' : 'bg-red-500/20 text-red-300'
                      }`}>
                        {v.valid ? 'VALID' : 'INVALID'}
                      </span>
                    </td>
                    <td className="px-3 py-2 text-slate-300">
                      {v.missingRequirements?.length ? v.missingRequirements.join(' • ') : 'All rules satisfied'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Expandable Full 12-Team Leaderboard */}
      <div className="broadcast-card p-5 space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h2 className="font-bold text-base">Complete 12-Team AI Leaderboard</h2>
          <span className="text-[11px] text-slate-400">
            Weights: Quality {evalData.weightsUsed?.overallQuality}% • Raid {evalData.weightsUsed?.raiderStrength}% •
            Defense {evalData.weightsUsed?.defenderStrength}% • Balance {evalData.weightsUsed?.squadBalance}% •
            Efficiency {evalData.weightsUsed?.budgetEfficiency}%
          </span>
        </div>

        <div className="space-y-2.5">
          {rankings.map((t) => {
            const isOpen = expandedTeam === t.teamId;
            return (
              <div key={t.teamId} className="rounded-xl bg-navy-950/80 border border-slate-800 overflow-hidden">
                <button
                  onClick={() => setExpandedTeam(isOpen ? null : t.teamId)}
                  className="w-full p-4 flex flex-wrap items-center justify-between gap-4 text-left hover:bg-navy-800/40 transition"
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <span className="font-display text-2xl font-extrabold text-slate-500 w-8">#{t.rank}</span>
                    <span
                      className="w-10 h-10 rounded-xl flex items-center justify-center font-display text-sm font-extrabold text-white shrink-0"
                      style={{ background: t.primaryColor }}
                    >
                      {t.shortCode}
                    </span>
                    <div className="min-w-0">
                      <div className="font-bold text-base text-white flex items-center gap-2">
                        {t.teamName}
                        {!t.squadComplete && (
                          <span className="px-2 py-0.5 rounded bg-amber-500/20 text-amber-300 text-[10px] font-bold">
                            Incomplete
                          </span>
                        )}
                      </div>
                      <div className="text-xs text-slate-400">
                        {t.playersPurchased} players ({t.raidersCount}R / {t.defendersCount}D / {t.allRoundersCount}AR) •
                        Spent {formatInrLakhs(t.totalSpending)} • Left {formatInrLakhs(t.remainingPurse)}
                      </div>
                    </div>
                  </div>
                  <div className="flex items-center gap-4">
                    <div className="hidden sm:flex gap-3 text-[11px] text-slate-300">
                      <span>Raid <b className="text-orange-300">{Number(t.raiderRating).toFixed(0)}</b></span>
                      <span>Def <b className="text-sky-300">{Number(t.defenderRating).toFixed(0)}</b></span>
                      <span>Bal <b className="text-emerald-300">{Number(t.squadBalanceScore).toFixed(0)}</b></span>
                      <span>Eff <b className="text-violet-300">{Number(t.budgetEfficiencyScore).toFixed(0)}</b></span>
                    </div>
                    <span className="font-display text-3xl font-extrabold text-amber-300">
                      {Number(t.overallTeamRating).toFixed(1)}
                    </span>
                    {isOpen ? <ChevronUp className="w-5 h-5 text-slate-400" /> : <ChevronDown className="w-5 h-5 text-slate-400" />}
                  </div>
                </button>

                {isOpen && (
                  <div className="p-4 pt-0 space-y-3 border-t border-slate-800/70">
                    <p className="text-xs text-slate-300 pt-3">{t.explanation}</p>
                    {t.squad?.length > 0 ? (
                      <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-2.5">
                        {t.squad.map((p) => {
                          const pos = getPositionStyle(p.position);
                          return (
                            <div key={p.playerId} className="p-2.5 rounded-xl bg-navy-900 border border-slate-800 flex items-center gap-2.5">
                              <PlayerAvatar src={p.profileImageUrl} name={p.playerName} position={p.position} size="sm" />
                              <div className="min-w-0 flex-1">
                                <div className="font-bold text-xs truncate">{p.playerName}</div>
                                <div className="flex items-center gap-1.5 mt-0.5">
                                  <span className={`px-1.5 py-0.5 rounded border text-[9px] font-bold ${pos.badge}`}>{pos.label}</span>
                                  <span className="text-[11px] font-bold text-emerald-300">{formatInrLakhs(p.purchasePrice)}</span>
                                </div>
                              </div>
                              <RatingBadge score={p.overallRating} />
                            </div>
                          );
                        })}
                      </div>
                    ) : (
                      <div className="text-xs text-slate-500">No players acquired by this franchise.</div>
                    )}
                  </div>
                )}
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}

