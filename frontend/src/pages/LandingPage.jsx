import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Radio,
  Brain,
  Shield,
  BarChart3,
  Trophy,
  ArrowRight,
  Flame,
  CheckCircle2,
  Users,
} from 'lucide-react';
import { PlayerAPI, TeamAPI } from '../api/client';
import PlayerAvatar from '../components/PlayerAvatar';
import { RatingBadge } from '../components/RatingGauge';
import { formatInrLakhs, getPositionStyle } from '../utils/format';

export default function LandingPage() {
  const [featured, setFeatured] = useState([]);
  const [teamCount, setTeamCount] = useState(12);

  useEffect(() => {
    PlayerAPI.list({ sortBy: 'rating', sortDir: 'desc' })
      .then((list) => setFeatured(list.slice(0, 4)))
      .catch(() => {});
    TeamAPI.list()
      .then((t) => setTeamCount(t.length))
      .catch(() => {});
  }, []);

  const features = [
    {
      icon: Radio,
      title: 'Live Broadcast Auction Room',
      desc: 'WebSocket-synced live bidding with transactional locks, countdowns, purse checks, and instant Sold/Unsold declarations.',
    },
    {
      icon: BarChart3,
      title: 'Transparent Rating Engine',
      desc: 'Position-specific normalized ratings (0–100) for Raiders, Defenders, and All-Rounders with admin-editable weights.',
    },
    {
      icon: Brain,
      title: 'ML Price & Performance Forecasting',
      desc: 'Linear (Ridge), Random Forest, and XGBoost models with MAE, RMSE, R², uncertainty intervals, and honest sample disclosures.',
    },
    {
      icon: Shield,
      title: 'Strict Winner Integrity',
      desc: 'Mode 1 awards the player strictly to the highest valid bid. Mode 2 provides separate AI team-suitability guidance.',
    },
  ];

  return (
    <div className="min-h-screen text-white">
      {/* Top Bar */}
      <header className="max-w-7xl mx-auto px-6 py-5 flex items-center justify-between">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-gradient-to-br from-orange-500 to-amber-400 flex items-center justify-center shadow-glowOrange">
            <Flame className="w-6 h-6 text-slate-950" />
          </div>
          <div>
            <div className="font-display text-2xl font-extrabold tracking-wide leading-none">
              PKL <span className="text-orange-400">AI</span> AUCTION
            </div>
            <div className="text-[10px] uppercase tracking-[0.22em] text-sky-400 font-semibold">
              Intelligent Pro Kabaddi Platform
            </div>
          </div>
        </div>
        <div className="flex items-center gap-3">
          <Link to="/dashboard" className="btn-ghost text-xs sm:text-sm">
            Dashboard
          </Link>
          <Link to="/auth" className="btn-blue text-xs sm:text-sm">
            Sign In
          </Link>
        </div>
      </header>

      {/* Hero */}
      <section className="max-w-7xl mx-auto px-6 pt-10 pb-16 grid lg:grid-cols-12 gap-10 items-center">
        <div className="lg:col-span-7 space-y-6">
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-orange-500/15 border border-orange-500/40 text-orange-300 text-xs font-bold uppercase tracking-wider">
            <span className="w-2 h-2 rounded-full bg-red-500 animate-pulse" />
            Real-Time WebSocket Auction + FastAPI ML Engine
          </div>
          <h1 className="font-display text-5xl sm:text-7xl font-extrabold leading-[0.95] tracking-tight uppercase">
            The Next-Gen <span className="text-transparent bg-clip-text bg-gradient-to-r from-orange-400 via-amber-300 to-sky-400">Pro Kabaddi</span> Live Auction Room
          </h1>
          <p className="text-slate-300 text-base sm:text-lg max-w-2xl leading-relaxed">
            A full-stack sports broadcast auction platform featuring verified player ratings,
            machine learning price predictions, AI squad suitability analysis, and real-time
            transactional bidding across all {teamCount} PKL franchises.
          </p>
          <div className="flex flex-wrap gap-3 pt-2">
            <Link to="/play" className="btn-primary !px-8 !py-4 text-lg">
              <Flame className="w-5 h-5" /> PLAY NOW (Private / Public / Solo)
            </Link>
            <Link to="/auction" className="btn-blue !px-6 !py-4 text-base">
              <Radio className="w-5 h-5" /> Live Auction Room
            </Link>
            <Link to="/players" className="btn-ghost !px-6 !py-4 text-base">
              Explore Players
            </Link>
          </div>
          <div className="flex flex-wrap gap-5 pt-4 text-xs text-slate-400">
            <span className="flex items-center gap-1.5">
              <CheckCircle2 className="w-4 h-4 text-emerald-400" /> Spring Boot 3.4 + Java 21
            </span>
            <span className="flex items-center gap-1.5">
              <CheckCircle2 className="w-4 h-4 text-sky-400" /> FastAPI + Scikit-learn / XGBoost
            </span>
            <span className="flex items-center gap-1.5">
              <CheckCircle2 className="w-4 h-4 text-orange-400" /> PostgreSQL + React + Recharts
            </span>
          </div>
        </div>

        <div className="lg:col-span-5 grid grid-cols-2 gap-3.5">
          {featured.map((p) => {
            const pos = getPositionStyle(p.position);
            return (
              <Link
                key={p.id}
                to={`/players/${p.id}`}
                className="broadcast-card p-3.5 hover:border-sky-400/60 transition group"
              >
                <div className="flex items-center gap-2.5">
                  <PlayerAvatar
                    src={p.profileImageUrl}
                    name={p.playerName}
                    position={p.position}
                    size="sm"
                  />
                  <div className="min-w-0">
                    <div className="font-bold text-sm truncate group-hover:text-sky-300">
                      {p.playerName}
                    </div>
                    <span className={`text-[10px] font-bold px-1.5 py-0.5 rounded border ${pos.badge}`}>
                      {pos.label}
                    </span>
                  </div>
                </div>
                <div className="mt-3 flex items-end justify-between">
                  <div>
                    <div className="text-[10px] uppercase text-slate-500">Rating</div>
                    <div className="font-display text-3xl font-extrabold text-amber-300 leading-none">
                      {Number(p.rating?.overallRating ?? 0).toFixed(0)}
                    </div>
                  </div>
                  <div className="text-right">
                    <RatingBadge score={p.rating?.overallRating} />
                    <div className="text-[11px] text-slate-400 mt-1">
                      Est. {formatInrLakhs(p.prediction?.predictedPrice ?? p.basePrice)}
                    </div>
                  </div>
                </div>
              </Link>
            );
          })}
        </div>
      </section>

      {/* Capabilities */}
      <section className="max-w-7xl mx-auto px-6 pb-20">
        <div className="grid sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {features.map(({ icon: Icon, title, desc }) => (
            <div key={title} className="broadcast-card p-5 space-y-3 hover:border-orange-500/40 transition">
              <div className="w-10 h-10 rounded-xl bg-sky-500/15 border border-sky-500/30 flex items-center justify-center text-sky-400">
                <Icon className="w-5 h-5" />
              </div>
              <h3 className="font-bold text-base text-white">{title}</h3>
              <p className="text-sm text-slate-400 leading-relaxed">{desc}</p>
            </div>
          ))}
        </div>

        <div className="mt-10 broadcast-glass p-6 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
          <div className="flex items-start gap-3">
            <Trophy className="w-7 h-7 text-amber-400 shrink-0 mt-0.5" />
            <div>
              <div className="font-bold text-white">Ready to run the full PKL auction workflow?</div>
              <div className="text-sm text-slate-400">
                Log in as Admin to control lots, declare winners, configure rating weights, or test AI Draft mode.
              </div>
            </div>
          </div>
          <Link to="/auth" className="btn-blue shrink-0">
            Open Control Panel <ArrowRight className="w-4 h-4" />
          </Link>
        </div>
      </section>
    </div>
  );
}

