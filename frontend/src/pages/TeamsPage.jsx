import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Shield, Users, ArrowRight } from 'lucide-react';
import { TeamAPI } from '../api/client';
import { formatInrLakhs } from '../utils/format';

export default function TeamsPage() {
  const [teams, setTeams] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    TeamAPI.list().then(setTeams).finally(() => setLoading(false));
  }, []);

  if (loading) return <div className="py-20 text-center text-slate-400">Loading 12 PKL franchises...</div>;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="font-display text-3xl sm:text-4xl font-extrabold uppercase tracking-wide flex items-center gap-2">
          <Shield className="w-8 h-8 text-orange-400" /> Team Management (12 Franchises)
        </h1>
        <p className="text-sm text-slate-400">
          Purse utilization, squad balance, average ratings, strongest players, and positional gaps
        </p>
      </div>

      <div className="grid sm:grid-cols-2 xl:grid-cols-3 gap-4">
        {teams.map((t) => {
          const spentPct = t.initialPurse > 0 ? (Number(t.totalSpending) / Number(t.initialPurse)) * 100 : 0;
          return (
            <Link
              key={t.id}
              to={`/teams/${t.id}`}
              className="broadcast-card p-5 space-y-4 hover:border-sky-400/60 transition group"
            >
              <div className="flex items-start justify-between gap-3">
                <div className="flex items-center gap-3">
                  <div
                    className="w-12 h-12 rounded-2xl flex items-center justify-center font-display text-xl font-extrabold text-white shadow-lg shrink-0"
                    style={{ background: `linear-gradient(135deg, ${t.primaryColor}, ${t.accentColor}88)` }}
                  >
                    {t.shortCode}
                  </div>
                  <div>
                    <h2 className="font-bold text-lg text-white group-hover:text-sky-300 leading-tight">
                      {t.teamName}
                    </h2>
                    <div className="text-xs text-slate-400">
                      {t.city} • {t.ownerName}
                    </div>
                  </div>
                </div>
                <ArrowRight className="w-4 h-4 text-slate-500 group-hover:text-sky-400 mt-1" />
              </div>

              <div className="space-y-1.5">
                <div className="flex items-center justify-between text-xs">
                  <span className="text-slate-400">Remaining Purse</span>
                  <span className="font-bold text-emerald-300">{formatInrLakhs(t.remainingPurse)}</span>
                </div>
                <div className="h-2 rounded-full bg-slate-800 overflow-hidden">
                  <div
                    className="h-full rounded-full bg-gradient-to-r from-orange-500 to-amber-400"
                    style={{ width: `${Math.min(100, spentPct)}%` }}
                  />
                </div>
                <div className="flex justify-between text-[10px] text-slate-500">
                  <span>Spent: {formatInrLakhs(t.totalSpending)}</span>
                  <span>Initial: {formatInrLakhs(t.initialPurse)}</span>
                </div>
              </div>

              <div className="grid grid-cols-4 gap-2 text-center bg-navy-950/75 rounded-xl p-2.5 text-xs">
                <div>
                  <div className="text-slate-500 text-[10px]">Squad</div>
                  <div className="font-bold text-white flex items-center justify-center gap-0.5">
                    <Users className="w-3 h-3" />
                    {t.squadSize}
                  </div>
                </div>
                <div>
                  <div className="text-slate-500 text-[10px]">Raid</div>
                  <div className="font-bold text-orange-300">{t.raidersCount}/{t.targetRaiders}</div>
                </div>
                <div>
                  <div className="text-slate-500 text-[10px]">Def</div>
                  <div className="font-bold text-sky-300">{t.defendersCount}/{t.targetDefenders}</div>
                </div>
                <div>
                  <div className="text-slate-500 text-[10px]">AR</div>
                  <div className="font-bold text-emerald-300">{t.allRoundersCount}/{t.targetAllRounders}</div>
                </div>
              </div>

              <div className="flex items-center justify-between text-xs pt-1 border-t border-slate-800/70">
                <span className="text-slate-300">
                  Total: <b>{t.squadSize}/{t.maxSquadSize}</b> • F: <b className="text-violet-300">{t.foreignPlayersCount ?? 0}/{t.maxForeignPlayers ?? 4}</b> • IND: <b className="text-sky-300">{t.indianPlayersCount ?? 0}</b>
                </span>
                <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                  t.squadRuleValid ? 'bg-emerald-500/20 text-emerald-300' : 'bg-amber-500/20 text-amber-300'
                }`}>
                  {t.squadRuleValid ? 'VALID' : `Min ${t.minSquadSize ?? 18}`}
                </span>
              </div>
            </Link>
          );
        })}
      </div>
    </div>
  );
}

