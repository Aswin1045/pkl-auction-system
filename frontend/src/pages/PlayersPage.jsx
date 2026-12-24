import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Search, SlidersHorizontal } from 'lucide-react';
import { DashboardAPI, PlayerAPI, TeamAPI } from '../api/client';
import PlayerAvatar from '../components/PlayerAvatar';
import { ProvenanceBadge, RatingBadge, StarRating } from '../components/RatingGauge';
import { formatInrLakhs, getPositionStyle } from '../utils/format';

export default function PlayersPage() {
  const [players, setPlayers] = useState([]);
  const [teams, setTeams] = useState([]);
  const [seasons, setSeasons] = useState(['Season 11']);
  const [search, setSearch] = useState('');
  const [position, setPosition] = useState('');
  const [status, setStatus] = useState('');
  const [season, setSeason] = useState('ALL');
  const [team, setTeam] = useState('ALL');
  const [sortBy, setSortBy] = useState('rating');
  const [sortDir, setSortDir] = useState('desc');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    TeamAPI.list().then(setTeams).catch(() => {});
    DashboardAPI.summary('ALL')
      .then((s) => {
        if (s?.availableSeasons?.length) setSeasons(s.availableSeasons);
      })
      .catch(() => {});
  }, []);

  useEffect(() => {
    setLoading(true);
    PlayerAPI.list({
      search: search || undefined,
      position: position || undefined,
      status: status || undefined,
      season: season === 'ALL' ? undefined : season,
      team: team === 'ALL' ? undefined : team,
      sortBy,
      sortDir,
    })
      .then(setPlayers)
      .finally(() => setLoading(false));
  }, [search, position, status, season, team, sortBy, sortDir]);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="font-display text-3xl sm:text-4xl font-extrabold uppercase tracking-wide">
            Player Database
          </h1>
          <p className="text-sm text-slate-400">
            Complete PKL franchise rosters, season records, ratings & verified provenance
          </p>
        </div>
        <span className="px-3 py-1.5 rounded-full bg-sky-500/15 border border-sky-500/40 text-xs font-extrabold text-sky-300">
          Showing {players.length} Players
        </span>
      </div>

      {/* Filters */}
      <div className="broadcast-card p-4 grid sm:grid-cols-2 lg:grid-cols-6 gap-3">
        <div className="relative lg:col-span-2">
          <Search className="w-4 h-4 text-slate-500 absolute left-3 top-3" />
          <input
            className="input-dark pl-9"
            placeholder="Search player, team, nationality..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
        <select className="input-dark" value={season} onChange={(e) => setSeason(e.target.value)}>
          <option value="ALL">All Seasons</option>
          {seasons.map((s) => (
            <option key={s} value={s}>
              {s}
            </option>
          ))}
        </select>
        <select className="input-dark" value={team} onChange={(e) => setTeam(e.target.value)}>
          <option value="ALL">All 12 Teams</option>
          {teams.map((t) => (
            <option key={t.id} value={t.teamName}>
              {t.teamName}
            </option>
          ))}
        </select>
        <select className="input-dark" value={position} onChange={(e) => setPosition(e.target.value)}>
          <option value="">All Positions</option>
          <option value="RAIDER">Raiders</option>
          <option value="DEFENDER">Defenders</option>
          <option value="ALL_ROUNDER">All-Rounders</option>
        </select>
        <div className="flex gap-2">
          <select className="input-dark" value={sortBy} onChange={(e) => setSortBy(e.target.value)}>
            <option value="rating">Sort: Rating</option>
            <option value="name">Sort: Name</option>
            <option value="price">Sort: Base Price</option>
            <option value="predicted">Sort: Est. Price</option>
            <option value="age">Sort: Age</option>
          </select>
          <button
            className="btn-ghost !px-3"
            title="Toggle sort direction"
            onClick={() => setSortDir((d) => (d === 'desc' ? 'asc' : 'desc'))}
          >
            <SlidersHorizontal className="w-4 h-4" />
          </button>
        </div>
      </div>

      {loading ? (
        <div className="text-center py-16 text-slate-400">Loading players...</div>
      ) : (
        <div className="grid sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
          {players.map((p) => {
            const pos = getPositionStyle(p.position);
            return (
              <Link
                key={p.id}
                to={`/players/${p.id}`}
                className="broadcast-card p-4 flex flex-col gap-3 hover:border-sky-400/60 transition group"
              >
                <div className="flex items-start gap-3">
                  <PlayerAvatar
                    src={p.profileImageUrl}
                    name={p.playerName}
                    position={p.position}
                    size="md"
                    showSourceTag
                  />
                  <div className="min-w-0 flex-1">
                    <div className="font-bold text-base leading-tight truncate group-hover:text-sky-300">
                      {p.playerName}
                    </div>
                    <div className="text-xs text-slate-400 mt-0.5 truncate">
                      {p.age ? `${p.age} yrs • ` : ''}{p.nationality}
                    </div>
                    <div className="flex flex-wrap items-center gap-1.5 mt-1.5">
                      <span className={`text-[10px] font-bold px-2 py-0.5 rounded border ${pos.badge}`}>
                        {pos.label}
                      </span>
                      <span className={`text-[10px] font-bold px-1.5 py-0.5 rounded border ${
                        (p.nationalityType || (p.nationality && p.nationality.trim().toLowerCase() !== 'india' ? 'FOREIGN' : 'INDIAN')) === 'FOREIGN'
                          ? 'bg-violet-500/20 border-violet-400/40 text-violet-200'
                          : 'bg-emerald-500/15 border-emerald-500/35 text-emerald-300'
                      }`}>
                        {p.nationalityType || (p.nationality && p.nationality.trim().toLowerCase() !== 'india' ? 'FOREIGN' : 'INDIAN')}
                      </span>
                      <span className="text-[10px] font-bold px-1.5 py-0.5 rounded bg-slate-800 text-slate-300">
                        {p.activeSeason || 'Season 11'}
                      </span>
                    </div>
                  </div>
                </div>

                <div className="flex items-center justify-between pt-2 border-t border-slate-800/80">
                  <div>
                    <div className="font-display text-2xl font-extrabold text-amber-300 leading-none">
                      {Number(p.rating?.overallRating ?? 0).toFixed(1)}
                      <span className="text-xs text-slate-400 font-sans"> /100</span>
                    </div>
                    <StarRating value={p.rating?.overallRating} />
                  </div>
                  <RatingBadge score={p.rating?.overallRating} />
                </div>

                <div className="grid grid-cols-3 gap-2 text-center bg-navy-950/70 rounded-xl p-2 text-[11px]">
                  <div>
                    <div className="text-slate-500">Mat</div>
                    <div className="font-bold text-white">
                      {p.statsVerified ? (p.latestStats?.matchesPlayed ?? 0) : '—'}
                    </div>
                  </div>
                  <div>
                    <div className="text-slate-500">Raid</div>
                    <div className="font-bold text-orange-300">
                      {p.statsVerified ? (p.latestStats?.totalRaidPoints ?? 0) : '—'}
                    </div>
                  </div>
                  <div>
                    <div className="text-slate-500">Tackle</div>
                    <div className="font-bold text-sky-300">
                      {p.statsVerified ? (p.latestStats?.totalTacklePoints ?? 0) : '—'}
                    </div>
                  </div>
                </div>

                <div className="flex items-center justify-between text-xs pt-1">
                  <span className="text-slate-400 truncate">
                    {p.previousTeam}
                  </span>
                  <span className="text-sky-300 font-bold shrink-0 ml-1">
                    {formatInrLakhs(p.basePrice)}
                  </span>
                </div>

                <div className="flex items-center justify-between gap-2">
                  <ProvenanceBadge source={p.dataSource} />
                  {!p.statsVerified && (
                    <span className="text-[10px] font-semibold text-amber-300">Roster Only</span>
                  )}
                </div>
              </Link>
            );
          })}
        </div>
      )}
    </div>
  );
}
