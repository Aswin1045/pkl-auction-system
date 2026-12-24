import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Users,
  Shield,
  Trophy,
  Wallet,
  Radio,
  ArrowRight,
  TrendingUp,
  History,
  CheckCircle2,
  ImageOff,
} from 'lucide-react';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
} from 'recharts';
import { DashboardAPI, PlayerAPI, TeamAPI } from '../api/client';
import { formatInrLakhs } from '../utils/format';
import PlayerAvatar from '../components/PlayerAvatar';
import { RatingBadge } from '../components/RatingGauge';

const COLORS = ['#F97316', '#38BDF8', '#10B981'];

export default function DashboardPage() {
  const [summary, setSummary] = useState(null);
  const [selectedSeason, setSelectedSeason] = useState('ALL');
  const [players, setPlayers] = useState([]);
  const [teams, setTeams] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    Promise.all([
      DashboardAPI.summary(selectedSeason),
      PlayerAPI.list({ sortBy: 'rating', sortDir: 'desc', season: selectedSeason === 'ALL' ? undefined : selectedSeason }),
      TeamAPI.list(),
    ])
      .then(([sum, p, t]) => {
        setSummary(sum);
        setPlayers(p);
        setTeams(t);
      })
      .finally(() => setLoading(false));
  }, [selectedSeason]);

  if (loading && !summary) {
    return <div className="text-center py-20 text-slate-400">Loading dynamic analytics dashboard...</div>;
  }

  const totalPurseLeft = teams.reduce((s, t) => s + Number(t.remainingPurse || 0), 0);
  const posCounts = [
    { name: 'Raiders', value: Number(summary?.raidersCount ?? 0) },
    { name: 'Defenders', value: Number(summary?.defendersCount ?? 0) },
    { name: 'All-Rounders', value: Number(summary?.allRoundersCount ?? 0) },
  ];

  const teamRosterChart = Object.entries(summary?.teamCounts || {}).map(([name, count]) => ({
    team: name.split(' ').slice(0, 2).join(' '),
    players: Number(count),
  }));

  const kpis = [
    { label: 'Total Unique Players', value: summary?.totalUniquePlayers ?? 0, icon: Users, color: 'text-sky-400' },
    { label: 'Active Season Squad', value: summary?.activeSeasonPlayers ?? 0, icon: CheckCircle2, color: 'text-emerald-400' },
    { label: 'Historical Season Rows', value: summary?.historicalPlayers ?? 0, icon: History, color: 'text-violet-400' },
    { label: 'Available for Auction', value: summary?.availableForAuction ?? 0, icon: Radio, color: 'text-orange-400' },
    { label: 'Raiders', value: summary?.raidersCount ?? 0, icon: TrendingUp, color: 'text-orange-300' },
    { label: 'Defenders', value: summary?.defendersCount ?? 0, icon: Shield, color: 'text-sky-300' },
    { label: 'All-Rounders', value: summary?.allRoundersCount ?? 0, icon: Trophy, color: 'text-emerald-300' },
    { label: 'Players Sold', value: summary?.soldPlayers ?? 0, icon: Wallet, color: 'text-amber-400' },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="font-display text-3xl sm:text-4xl font-extrabold uppercase tracking-wide">
            Analytics Dashboard
          </h1>
          <p className="text-sm text-slate-400">
            Live database counts across all 12 PKL franchises • Latest verified roster:{' '}
            <b className="text-sky-300">{summary?.latestVerifiedSeason || 'Season 11 (2024)'}</b>
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2.5">
          <select
            className="input-dark !w-auto text-xs font-semibold"
            value={selectedSeason}
            onChange={(e) => setSelectedSeason(e.target.value)}
          >
            <option value="ALL">All Seasons</option>
            {(summary?.availableSeasons || ['Season 11']).map((s) => (
              <option key={s} value={s}>
                {s}
              </option>
            ))}
          </select>
          <Link to="/auction" className="btn-primary text-xs">
            <Radio className="w-4 h-4" /> Open Live Auction
          </Link>
        </div>
      </div>

      {/* 8 Dynamic Database KPIs */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-3.5">
        {kpis.map(({ label, value, icon: Icon, color }) => (
          <div key={label} className="broadcast-card p-4 flex items-center justify-between">
            <div>
              <div className="text-[11px] font-semibold uppercase tracking-wider text-slate-400">
                {label}
              </div>
              <div className="font-display text-3xl font-extrabold mt-1 text-white">{value}</div>
            </div>
            <div className={`w-10 h-10 rounded-xl bg-navy-800 border border-slate-700 flex items-center justify-center ${color}`}>
              <Icon className="w-5 h-5" />
            </div>
          </div>
        ))}
      </div>

      {/* Data Quality Banner */}
      <div className="broadcast-glass px-4 py-3 flex flex-wrap items-center justify-between gap-3 text-xs">
        <div className="flex flex-wrap items-center gap-4 text-slate-300">
          <span>
            Franchise Purse Pool: <b className="text-emerald-300">{formatInrLakhs(totalPurseLeft)}</b>
          </span>
          <span>
            Detailed Stats Verified: <b className="text-sky-300">{summary?.statsVerifiedCount ?? 0}</b>
          </span>
          <span className="flex items-center gap-1">
            <ImageOff className="w-3.5 h-3.5 text-amber-400" />
            Fallback Avatars: <b className="text-amber-300">{summary?.missingImageCount ?? 0}</b>
          </span>
        </div>
        <Link to="/admin" className="text-sky-400 font-semibold hover:underline">
          Import Kaggle / CSV Stats →
        </Link>
      </div>

      {/* Charts */}
      <div className="grid lg:grid-cols-12 gap-5">
        <div className="lg:col-span-8 broadcast-card p-5">
          <div className="flex items-center justify-between mb-4">
            <h2 className="font-bold text-base flex items-center gap-2">
              <Shield className="w-4 h-4 text-sky-400" /> Verified Roster Count by Team ({selectedSeason === 'ALL' ? 'Season 11' : selectedSeason})
            </h2>
          </div>
          <div className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={teamRosterChart} margin={{ bottom: 26 }}>
                <XAxis dataKey="team" stroke="#94A3B8" fontSize={10} angle={-25} textAnchor="end" interval={0} />
                <YAxis stroke="#94A3B8" fontSize={12} allowDecimals={false} />
                <Tooltip
                  contentStyle={{
                    backgroundColor: '#070F22',
                    borderColor: '#334155',
                    borderRadius: '12px',
                    color: '#fff',
                  }}
                />
                <Bar dataKey="players" name="Players" fill="#38BDF8" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="lg:col-span-4 broadcast-card p-5 flex flex-col">
          <h2 className="font-bold text-base mb-4">Position Breakdown</h2>
          <div className="h-56 flex-1">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={posCounts}
                  dataKey="value"
                  nameKey="name"
                  cx="50%"
                  cy="50%"
                  innerRadius={52}
                  outerRadius={80}
                  paddingAngle={4}
                >
                  {posCounts.map((_, i) => (
                    <Cell key={i} fill={COLORS[i % COLORS.length]} />
                  ))}
                </Pie>
                <Tooltip
                  contentStyle={{
                    backgroundColor: '#070F22',
                    borderColor: '#334155',
                    borderRadius: '12px',
                    color: '#fff',
                  }}
                />
              </PieChart>
            </ResponsiveContainer>
          </div>
          <div className="flex justify-center gap-4 text-xs mt-2">
            {posCounts.map((p, i) => (
              <span key={p.name} className="flex items-center gap-1.5 text-slate-300">
                <span className="w-2.5 h-2.5 rounded-full" style={{ background: COLORS[i] }} />
                {p.name}: <b>{p.value}</b>
              </span>
            ))}
          </div>
        </div>
      </div>

      {/* Top Rated */}
      <div className="broadcast-card p-5">
        <div className="flex items-center justify-between mb-4">
          <h2 className="font-bold text-base">Top-Rated Players ({selectedSeason === 'ALL' ? 'All Seasons' : selectedSeason})</h2>
          <Link to="/players" className="text-xs font-semibold text-sky-400 hover:underline flex items-center gap-1">
            Browse all {summary?.totalUniquePlayers ?? players.length} players <ArrowRight className="w-3.5 h-3.5" />
          </Link>
        </div>
        <div className="grid sm:grid-cols-2 lg:grid-cols-4 gap-3">
          {players.slice(0, 8).map((p) => (
            <Link
              key={p.id}
              to={`/players/${p.id}`}
              className="p-3 rounded-xl bg-navy-800/60 border border-slate-700/60 hover:border-sky-400/60 transition flex items-center gap-3"
            >
              <PlayerAvatar src={p.profileImageUrl} name={p.playerName} position={p.position} size="sm" />
              <div className="min-w-0 flex-1">
                <div className="font-bold text-sm truncate">{p.playerName}</div>
                <div className="text-[11px] text-slate-400 truncate">{p.previousTeam}</div>
                <div className="mt-1 flex items-center gap-1.5">
                  <span className="text-xs font-extrabold text-amber-300">
                    {Number(p.rating?.overallRating ?? 0).toFixed(1)}
                  </span>
                  <RatingBadge score={p.rating?.overallRating} />
                </div>
              </div>
            </Link>
          ))}
        </div>
      </div>
    </div>
  );
}
