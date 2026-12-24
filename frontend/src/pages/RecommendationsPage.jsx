import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Sparkles, Shield, Users } from 'lucide-react';
import { AiAPI, PlayerAPI, TeamAPI } from '../api/client';
import PlayerAvatar from '../components/PlayerAvatar';
import { ProvenanceBadge } from '../components/RatingGauge';
import { formatInrLakhs, getPositionStyle } from '../utils/format';

export default function RecommendationsPage() {
  const [teams, setTeams] = useState([]);
  const [players, setPlayers] = useState([]);
  const [selectedTeamId, setSelectedTeamId] = useState('');
  const [selectedPlayerId, setSelectedPlayerId] = useState('');
  const [teamRecs, setTeamRecs] = useState(null);
  const [playerSuit, setPlayerSuit] = useState(null);

  useEffect(() => {
    TeamAPI.list().then((t) => {
      setTeams(t);
      if (t.length > 0) setSelectedTeamId(String(t[0].id));
    });
    PlayerAPI.list({ sortBy: 'rating', sortDir: 'desc' }).then((p) => {
      setPlayers(p);
      if (p.length > 0) setSelectedPlayerId(String(p[0].id));
    });
  }, []);

  useEffect(() => {
    if (selectedTeamId) {
      AiAPI.recommendForTeam(selectedTeamId, 10).then(setTeamRecs).catch(() => {});
    }
  }, [selectedTeamId]);

  useEffect(() => {
    if (selectedPlayerId) {
      AiAPI.teamSuitability(selectedPlayerId).then(setPlayerSuit).catch(() => {});
    }
  }, [selectedPlayerId]);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="font-display text-3xl sm:text-4xl font-extrabold uppercase tracking-wide flex items-center gap-2">
            <Sparkles className="w-8 h-8 text-sky-400" /> AI Player Recommendations
          </h1>
          <p className="text-sm text-slate-400">
            Mode 2 analytical guidance — matches players to franchise squad balance, positional needs, and remaining purse
          </p>
        </div>
        <ProvenanceBadge source="AI_RECOMMENDATION" />
      </div>

      <div className="p-3.5 rounded-xl bg-indigo-500/10 border border-indigo-500/30 text-xs text-indigo-200">
        <b>Important Distinction:</b> AI Suitability scores are advisory scouting recommendations only and never override valid live bids in Real Auction mode.
      </div>

      <div className="grid xl:grid-cols-2 gap-5">
        {/* Best Players for Selected Team */}
        <div className="broadcast-card p-5 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="font-bold text-base flex items-center gap-2">
              <Shield className="w-4 h-4 text-orange-400" /> Best Players for Team
            </h2>
            <select
              className="input-dark !w-auto text-xs"
              value={selectedTeamId}
              onChange={(e) => setSelectedTeamId(e.target.value)}
            >
              {teams.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.teamName} ({formatInrLakhs(t.remainingPurse)})
                </option>
              ))}
            </select>
          </div>

          <div className="space-y-2.5 max-h-[540px] overflow-y-auto pr-1">
            {teamRecs?.recommendations?.map((rec) => {
              const pos = getPositionStyle(rec.position);
              return (
                <Link
                  key={rec.playerId}
                  to={`/players/${rec.playerId}`}
                  className="p-3 rounded-xl bg-navy-950/75 border border-slate-800 hover:border-sky-400/50 transition flex items-start gap-3"
                >
                  <PlayerAvatar src={rec.profileImageUrl} name={rec.playerName} position={rec.position} size="sm" />
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-bold text-sm truncate">{rec.playerName}</span>
                      <span className="font-display text-2xl font-extrabold text-sky-400 leading-none">
                        {Number(rec.recommendationScore).toFixed(0)}
                      </span>
                    </div>
                    <div className="flex flex-wrap items-center gap-1.5 mt-1 text-[10px]">
                      <span className={`px-1.5 py-0.5 rounded border font-bold ${pos.badge}`}>{pos.label}</span>
                      <span className="px-1.5 py-0.5 rounded bg-slate-800 text-slate-300">
                        Budget: {rec.budgetFit}
                      </span>
                      <span className="px-1.5 py-0.5 rounded bg-slate-800 text-slate-300">
                        Need: {rec.positionNeed}
                      </span>
                      <span className="text-orange-300 font-bold">
                        Est: {formatInrLakhs(rec.estimatedPrice)}
                      </span>
                    </div>
                    <p className="text-[11px] text-slate-400 mt-1.5">{rec.explanation}</p>
                  </div>
                </Link>
              );
            })}
          </div>
        </div>

        {/* Best Teams for Selected Player */}
        <div className="broadcast-card p-5 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="font-bold text-base flex items-center gap-2">
              <Users className="w-4 h-4 text-sky-400" /> Best-Fit Teams for Player
            </h2>
            <select
              className="input-dark !w-auto text-xs"
              value={selectedPlayerId}
              onChange={(e) => setSelectedPlayerId(e.target.value)}
            >
              {players.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.playerName} ({p.position})
                </option>
              ))}
            </select>
          </div>

          <div className="space-y-2.5 max-h-[540px] overflow-y-auto pr-1">
            {playerSuit?.rankings?.map((item, idx) => (
              <div
                key={item.teamId}
                className={`p-3 rounded-xl border ${
                  idx === 0 ? 'bg-sky-500/15 border-sky-400/60' : 'bg-navy-950/75 border-slate-800'
                }`}
              >
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <span className="text-xs font-extrabold text-slate-400">#{idx + 1}</span>
                    <span
                      className="w-3 h-3 rounded-full"
                      style={{ background: item.primaryColor }}
                    />
                    <span className="font-bold text-sm">{item.teamName}</span>
                    {idx === 0 && (
                      <span className="px-2 py-0.5 rounded bg-sky-500/25 text-sky-300 text-[10px] font-bold">
                        TOP AI FIT
                      </span>
                    )}
                  </div>
                  <span className="font-display text-2xl font-extrabold text-emerald-300 leading-none">
                    {Number(item.suitabilityScore).toFixed(0)}
                  </span>
                </div>
                <div className="text-[11px] text-slate-300 mt-1.5">{item.explanation}</div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}

