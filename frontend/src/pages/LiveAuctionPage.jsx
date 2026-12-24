import React, { useCallback, useEffect, useRef, useState } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import {
  Radio,
  Gavel,
  Timer,
  SkipForward,
  CheckCircle2,
  XCircle,
  Sparkles,
  Brain,
  AlertCircle,
  Trophy,
  Bot,
} from 'lucide-react';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
} from 'recharts';
import { AiAPI, AuctionAPI, getWsEndpoint } from '../api/client';
import { useAuth } from '../context/AuthContext';
import PlayerAvatar from '../components/PlayerAvatar';
import {
  ProvenanceBadge,
  RatingBadge,
  RatingBar,
  RatingGauge,
  StarRating,
} from '../components/RatingGauge';
import { formatInrLakhs, getPositionStyle } from '../utils/format';

export default function LiveAuctionPage() {
  const { user, isAdmin, isTeamOwner } = useAuth();
  const [auctions, setAuctions] = useState([]);
  const [auction, setAuction] = useState(null);
  const [suitability, setSuitability] = useState(null);
  const [selectedTeamId, setSelectedTeamId] = useState('');
  const [customBid, setCustomBid] = useState('');
  const [countdown, setCountdown] = useState(0);
  const [wsConnected, setWsConnected] = useState(false);
  const [banner, setBanner] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const clientRef = useRef(null);

  const loadInitial = useCallback(async () => {
    try {
      const list = await AuctionAPI.list();
      setAuctions(list);
      if (list.length > 0) {
        const live = list.find((a) => a.status === 'LIVE') || list[0];
        setAuction(live);
      }
    } catch {
      setError('Unable to reach backend auction server.');
    }
  }, []);

  useEffect(() => {
    loadInitial();
  }, [loadInitial]);

  // Default selected team
  useEffect(() => {
    if (!auction?.teams?.length) return;
    if (user?.teamId) {
      setSelectedTeamId(String(user.teamId));
    } else if (!selectedTeamId) {
      setSelectedTeamId(String(auction.teams[0].id));
    }
  }, [auction, user, selectedTeamId]);

  // Fetch AI team suitability when current player changes
  const currentLotId = auction?.currentLot?.id;
  const currentPlayerId = auction?.currentLot?.player?.id;
  useEffect(() => {
    if (!currentPlayerId) {
      setSuitability(null);
      return;
    }
    AiAPI.teamSuitability(currentPlayerId)
      .then(setSuitability)
      .catch(() => setSuitability(null));
  }, [currentPlayerId, auction?.soldCount]);

  // Real-time STOMP WebSocket subscription
  useEffect(() => {
    if (!auction?.id) return;
    const stomp = new Client({
      webSocketFactory: () => new SockJS(getWsEndpoint()),
      reconnectDelay: 4000,
      onConnect: () => {
        setWsConnected(true);
        stomp.subscribe(`/topic/auction/${auction.id}`, (frame) => {
          try {
            const event = JSON.parse(frame.body);
            if (event.payload) setAuction(event.payload);
            if (event.message) {
              setBanner({ type: event.eventType, text: event.message });
              setTimeout(() => setBanner(null), 5000);
            }
          } catch {
            // ignore malformed frames
          }
        });
      },
      onDisconnect: () => setWsConnected(false),
      onStompError: () => setWsConnected(false),
    });
    stomp.activate();
    clientRef.current = stomp;
    return () => {
      stomp.deactivate();
      setWsConnected(false);
    };
  }, [auction?.id]);

  // Countdown timer sync
  useEffect(() => {
    const endsAt = auction?.currentLot?.lotEndsAt;
    if (!endsAt) {
      setCountdown(0);
      return;
    }
    const tick = () => {
      const diff = Math.max(0, Math.round((new Date(endsAt).getTime() - Date.now()) / 1000));
      setCountdown(diff);
    };
    tick();
    const id = setInterval(tick, 1000);
    return () => clearInterval(id);
  }, [auction?.currentLot?.lotEndsAt]);

  // Periodic safety refresh if WebSocket disconnected
  useEffect(() => {
    if (wsConnected || !auction?.id) return;
    const id = setInterval(() => {
      AuctionAPI.get(auction.id).then(setAuction).catch(() => {});
    }, 6000);
    return () => clearInterval(id);
  }, [wsConnected, auction?.id]);

  const runAction = async (fn, successMsg) => {
    setError('');
    setBusy(true);
    try {
      const nextState = await fn();
      if (nextState && nextState.id) setAuction(nextState);
      if (successMsg) {
        setBanner({ type: 'INFO', text: successMsg });
        setTimeout(() => setBanner(null), 4000);
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Action failed. Check permissions or bid rules.');
    } finally {
      setBusy(false);
    }
  };

  if (!auction) {
    return (
      <div className="py-20 text-center text-slate-400">
        {error || 'Loading Live Auction Broadcast Room...'}
      </div>
    );
  }

  const lot = auction.currentLot;
  const player = lot?.player;
  const stats = player?.latestStats || {};
  const rating = player?.rating || {};
  const pred = player?.prediction || {};
  const pos = getPositionStyle(player?.position);

  const minNextBid = lot
    ? lot.highestTeamId
      ? Number(lot.currentBid) + Number(auction.bidIncrement)
      : Number(lot.basePrice)
    : 0;

  const canBid = isAdmin || isTeamOwner;

  const perfChartData = [
    { name: 'Raid', rating: Number(rating.raidRating ?? 0) },
    { name: 'Defense', rating: Number(rating.defenseRating ?? 0) },
    { name: 'Consistency', rating: Number(rating.consistencyRating ?? 0) },
    { name: 'Overall', rating: Number(rating.overallRating ?? 0) },
  ];

  const handlePlaceBid = (amount) => {
    if (!selectedTeamId || !lot) return;
    runAction(
      () =>
        AuctionAPI.placeBid({
          auctionId: auction.id,
          auctionPlayerId: lot.id,
          teamId: Number(selectedTeamId),
          amount: Number(amount),
        }),
      null
    );
  };

  const handleAiDraft = async () => {
    if (!player) return;
    setError('');
    setBusy(true);
    try {
      const res = await AiAPI.draftAssign(auction.id, player.id);
      setBanner({
        type: 'AI_DRAFT',
        text: `AI Draft: ${res.playerName} → ${res.assignedTeamName} (${formatInrLakhs(res.assignedPrice)})`,
      });
      const refreshed = await AuctionAPI.get(auction.id);
      setAuction(refreshed);
    } catch (err) {
      setError(err.response?.data?.message || 'AI Draft assignment failed.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-4">
      {/* Broadcast Top Strip */}
      <div className="broadcast-card px-4 py-3 flex flex-wrap items-center justify-between gap-3 border-sky-500/30">
        <div className="flex items-center gap-3">
          <div className="flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-red-500/20 border border-red-500/50 text-red-300 text-xs font-extrabold uppercase tracking-wider">
            <Radio className="w-3.5 h-3.5 animate-pulse" />
            {auction.status}
          </div>
          <div>
            <h1 className="font-display text-2xl font-extrabold uppercase tracking-wide leading-none">
              {auction.title}
            </h1>
            <div className="text-[11px] text-slate-400">
              {auction.season} • Lots: <b>{auction.soldCount}</b> Sold / <b>{auction.unsoldCount}</b> Unsold /{' '}
              <b>{auction.queuedCount}</b> Queued
            </div>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {auctions.length > 1 && (
            <select
              className="input-dark !py-1.5 !w-auto text-xs"
              value={auction.id}
              onChange={(e) => AuctionAPI.get(e.target.value).then(setAuction)}
            >
              {auctions.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.title}
                </option>
              ))}
            </select>
          )}
          <span
            className={`px-2.5 py-1 rounded-full text-[11px] font-bold border ${
              wsConnected
                ? 'bg-emerald-500/15 text-emerald-300 border-emerald-500/40'
                : 'bg-amber-500/15 text-amber-300 border-amber-500/40'
            }`}
          >
            {wsConnected ? 'WS Connected' : 'Polling Sync'}
          </span>
        </div>
      </div>

      {/* Live Event Banner */}
      {banner && (
        <div className="px-4 py-2.5 rounded-xl bg-gradient-to-r from-orange-500/25 via-amber-500/20 to-sky-500/20 border border-orange-400/50 text-white text-sm font-bold flex items-center gap-2 animate-player-enter">
          <Trophy className="w-4 h-4 text-amber-300 shrink-0" />
          <span>{banner.text}</span>
        </div>
      )}

      {error && (
        <div className="px-4 py-2.5 rounded-xl bg-red-500/15 border border-red-500/40 text-red-300 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {/* MAIN 3-COLUMN AUCTION STAGE */}
      {lot && player ? (
        <div key={currentLotId} className="grid xl:grid-cols-12 gap-4 animate-player-enter">
          {/* LEFT: Player Portrait & Identity */}
          <div className="xl:col-span-3 broadcast-card p-4 flex flex-col gap-3 border-orange-500/25">
            <div className="flex items-center justify-between text-[11px] uppercase tracking-wider font-bold text-slate-400">
              <span>Lot #{lot.lotOrder}</span>
              <div className="flex items-center gap-1.5">
                {(() => {
                  const natType = player.nationalityType || (player.nationality && player.nationality.trim().toLowerCase() !== 'india' ? 'FOREIGN' : 'INDIAN');
                  return (
                    <span className={`px-2 py-0.5 rounded-full border text-[10px] font-extrabold ${
                      natType === 'FOREIGN'
                        ? 'bg-violet-500/25 border-violet-400/50 text-violet-200'
                        : 'bg-emerald-500/15 border-emerald-500/40 text-emerald-300'
                    }`}>
                      {natType}
                    </span>
                  );
                })()}
                <span className={`px-2 py-0.5 rounded-full border ${pos.badge}`}>{pos.label}</span>
              </div>
            </div>

            <PlayerAvatar
              src={player.profileImageUrl}
              name={player.playerName}
              position={player.position}
              rating={rating.overallRating}
              size="hero"
            />

            <div className="space-y-1">
              <h2 className="font-display text-3xl font-extrabold uppercase tracking-wide leading-tight text-white">
                {player.playerName}
              </h2>
              <div className="text-xs text-slate-300">
                Age <b>{player.age}</b> • {player.nationality} • Cat <b>{player.category}</b>
              </div>
              <div className="text-xs text-slate-400">
                Previous Team: <b className="text-sky-300">{player.previousTeam}</b>
              </div>
            </div>

            <div className="flex items-center justify-between pt-2 border-t border-slate-800">
              <RatingGauge value={rating.overallRating} size={74} label="OVR" />
              <div className="text-right space-y-1">
                <RatingBadge score={rating.overallRating} />
                <div>
                  <StarRating value={rating.overallRating} />
                </div>
                <ProvenanceBadge source={player.dataSource} />
              </div>
            </div>
          </div>

          {/* CENTER: Stats, Chart, AI Valuation & Strengths/Weaknesses */}
          <div className="xl:col-span-5 broadcast-card p-4 space-y-4">
            <div className="grid grid-cols-3 sm:grid-cols-6 gap-2 text-center">
              {[
                ['Matches', stats.matchesPlayed ?? 0, 'text-white'],
                ['Raid Pts', stats.totalRaidPoints ?? 0, 'text-orange-300'],
                ['Tackle Pts', stats.totalTacklePoints ?? 0, 'text-sky-300'],
                ['Succ Raids', stats.successfulRaids ?? 0, 'text-white'],
                ['Succ Tackles', stats.successfulTackles ?? 0, 'text-white'],
                ['Super R/T', `${stats.superRaids ?? 0}/${stats.superTackles ?? 0}`, 'text-amber-300'],
              ].map(([lbl, val, cls]) => (
                <div key={lbl} className="p-2 rounded-xl bg-navy-950/80 border border-slate-800">
                  <div className="text-[10px] uppercase text-slate-500">{lbl}</div>
                  <div className={`font-display text-xl font-extrabold mt-0.5 ${cls}`}>{val}</div>
                </div>
              ))}
            </div>

            <div className="grid sm:grid-cols-2 gap-4 items-center">
              <div className="space-y-2.5">
                <RatingBar label="Raiding Rating" value={rating.raidRating} color="#F97316" />
                <RatingBar label="Defending Rating" value={rating.defenseRating} color="#38BDF8" />
                <RatingBar label="Consistency" value={rating.consistencyRating} color="#10B981" />
                <RatingBar label="Raid Success %" value={stats.raidSuccessRate} color="#FB923C" suffix="%" />
                <RatingBar label="Tackle Success %" value={stats.tackleSuccessRate} color="#0EA5E9" suffix="%" />
              </div>
              <div className="h-40 bg-navy-950/60 rounded-xl p-2 border border-slate-800">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={perfChartData}>
                    <XAxis dataKey="name" stroke="#94A3B8" fontSize={10} />
                    <YAxis domain={[0, 100]} stroke="#94A3B8" fontSize={10} />
                    <Tooltip
                      contentStyle={{ backgroundColor: '#070F22', borderColor: '#334155', borderRadius: '8px' }}
                    />
                    <Bar dataKey="rating" fill="#38BDF8" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>

            {/* AI Valuation Strip */}
            <div className="p-3 rounded-xl bg-gradient-to-r from-violet-950/60 via-navy-900 to-sky-950/50 border border-violet-500/35 flex flex-wrap items-center justify-between gap-3">
              <div>
                <div className="flex items-center gap-1.5 text-[11px] font-bold uppercase text-violet-300">
                  <Brain className="w-3.5 h-3.5" /> AI Predicted Auction Value
                </div>
                <div className="font-display text-3xl font-extrabold text-white leading-tight">
                  {formatInrLakhs(pred.predictedPrice)}
                  <span className="text-xs font-sans text-slate-400 ml-2">
                    Range: {formatInrLakhs(pred.priceRangeLow)} – {formatInrLakhs(pred.priceRangeHigh)}
                  </span>
                </div>
              </div>
              <div className="text-right text-[11px]">
                <ProvenanceBadge source="AI_PREDICTED" />
                <div className="text-slate-300 mt-1">
                  Exp. {pred.expectedRaidPointsSeason ?? 0}R / {pred.expectedTacklePointsSeason ?? 0}T pts
                </div>
              </div>
            </div>

            {/* Strengths & Weaknesses */}
            <div className="grid sm:grid-cols-2 gap-2.5 text-xs">
              <div className="p-2.5 rounded-xl bg-emerald-500/10 border border-emerald-500/25">
                <div className="font-bold text-emerald-300 uppercase text-[10px]">Strengths</div>
                <div className="text-slate-200 mt-0.5">{player.strengths}</div>
              </div>
              <div className="p-2.5 rounded-xl bg-orange-500/10 border border-orange-500/25">
                <div className="font-bold text-orange-300 uppercase text-[10px]">Weaknesses</div>
                <div className="text-slate-200 mt-0.5">{player.weaknesses}</div>
              </div>
            </div>

            {/* Advisory AI Team Suitability (Mode 2) */}
            {suitability?.recommendedTeam && (
              <div className="p-3 rounded-xl bg-sky-500/10 border border-sky-500/30 text-xs">
                <div className="flex items-center justify-between gap-2">
                  <span className="flex items-center gap-1.5 font-bold text-sky-300">
                    <Sparkles className="w-3.5 h-3.5" /> AI Recommended Fit (Advisory Only)
                  </span>
                  <span className="font-bold text-white">
                    {suitability.recommendedTeam.teamName} ({Number(suitability.recommendedTeam.suitabilityScore).toFixed(0)}/100)
                  </span>
                </div>
                <div className="text-[11px] text-slate-300 mt-1">
                  {suitability.recommendedTeam.explanation}
                </div>
              </div>
            )}
          </div>

          {/* RIGHT: Bidding Console & Admin Controls */}
          <div className="xl:col-span-4 broadcast-card p-4 flex flex-col justify-between gap-4 border-sky-500/30">
            <div className="space-y-3">
              {/* Countdown & Bid Display */}
              <div className="flex items-center justify-between">
                <div className="text-xs font-bold uppercase tracking-wider text-slate-400">
                  Live Bidding Status
                </div>
                <div
                  className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-full font-display text-lg font-extrabold border ${
                    countdown <= 0
                      ? 'bg-red-600/30 text-red-200 border-red-400/70'
                      : countdown <= 10
                      ? 'bg-red-500/20 text-red-300 border-red-500/50 animate-pulse'
                      : 'bg-navy-950 text-sky-300 border-sky-500/40'
                  }`}
                >
                  <Timer className="w-4 h-4" /> {countdown <= 0 ? 'TIME UP' : `${countdown}s`}
                  <span className="text-[10px] font-sans text-slate-400">/ {auction.timerSeconds}s</span>
                </div>
              </div>

              <div className="grid grid-cols-2 gap-2.5">
                <div className="p-3 rounded-xl bg-navy-950 border border-slate-800">
                  <div className="text-[10px] uppercase text-slate-500">Base Price</div>
                  <div className="font-display text-2xl font-extrabold text-white">
                    {formatInrLakhs(lot.basePrice)}
                  </div>
                </div>
                <div className="p-3 rounded-xl bg-navy-950 border border-slate-800">
                  <div className="text-[10px] uppercase text-slate-500">Bid Increment</div>
                  <div className="font-display text-2xl font-extrabold text-sky-400">
                    +{formatInrLakhs(auction.bidIncrement)}
                  </div>
                </div>
              </div>

              <div className="p-4 rounded-2xl bg-gradient-to-br from-orange-500/20 via-navy-950 to-navy-900 border border-orange-500/45 text-center space-y-1">
                <div className="text-[11px] font-bold uppercase tracking-[0.2em] text-orange-300">
                  Current Highest Bid
                </div>
                <div className="font-display text-5xl font-extrabold text-white leading-none">
                  {lot.highestTeamId ? formatInrLakhs(lot.currentBid) : 'NO BIDS'}
                </div>
                <div className="text-sm font-bold text-amber-300 pt-1">
                  {lot.highestTeamName ? `Leading: ${lot.highestTeamName}` : 'Opening at Base Price'}
                </div>
              </div>

              {/* Team Bidding Controls */}
              <div className="space-y-2.5 pt-1">
                <label className="block text-[11px] font-bold uppercase text-slate-400">
                  Bidding Team (Mode 1: Highest Valid Bid Wins)
                </label>
                <select
                  className="input-dark text-xs"
                  value={selectedTeamId}
                  onChange={(e) => setSelectedTeamId(e.target.value)}
                  disabled={!canBid || (isTeamOwner && !isAdmin && Boolean(user?.teamId))}
                >
                  {auction.teams.map((t) => (
                    <option key={t.id} value={t.id}>
                      {t.teamName} ({formatInrLakhs(t.remainingPurse)} left)
                    </option>
                  ))}
                </select>

                {canBid ? (
                  <>
                    <div className="grid grid-cols-2 gap-2">
                      <button
                        disabled={busy || countdown <= 0}
                        onClick={() => handlePlaceBid(minNextBid)}
                        className="btn-primary w-full disabled:opacity-40"
                      >
                        <Gavel className="w-4 h-4" /> Bid {formatInrLakhs(minNextBid)}
                      </button>
                      <button
                        disabled={busy || countdown <= 0}
                        onClick={() => handlePlaceBid(minNextBid + Number(auction.bidIncrement))}
                        className="btn-blue w-full disabled:opacity-40"
                      >
                        Jump {formatInrLakhs(minNextBid + Number(auction.bidIncrement))}
                      </button>
                    </div>
                    <div className="flex gap-2">
                      <input
                        type="number"
                        step="1"
                        min={minNextBid}
                        placeholder={`Custom ₹L (min ${minNextBid})`}
                        className="input-dark text-xs"
                        value={customBid}
                        onChange={(e) => setCustomBid(e.target.value)}
                      />
                      <button
                        disabled={busy || !customBid || countdown <= 0}
                        onClick={() => {
                          handlePlaceBid(Number(customBid));
                          setCustomBid('');
                        }}
                        className="btn-ghost shrink-0 text-xs disabled:opacity-40"
                      >
                        Place
                      </button>
                    </div>
                  </>
                ) : (
                  <div className="p-2.5 rounded-xl bg-navy-950 border border-slate-800 text-xs text-slate-400 text-center">
                    Sign in as <b>Admin</b> or <b>Team Owner</b> to place live bids.
                  </div>
                )}
              </div>
            </div>

            {/* Admin Controls */}
            {isAdmin && (
              <div className="pt-3 border-t border-slate-800 space-y-2">
                <div className="text-[10px] font-bold uppercase tracking-wider text-slate-500">
                  Admin Auctioneer Console
                </div>
                <div className="flex items-center gap-2 text-xs">
                  <span className="text-slate-400 shrink-0 flex items-center gap-1">
                    <Timer className="w-3.5 h-3.5" /> Bid Time:
                  </span>
                  <select
                    className="input-dark !py-1.5 text-xs"
                    disabled={busy}
                    value={auction.timerSeconds}
                    onChange={(e) => runAction(() => AuctionAPI.updateTimer(auction.id, Number(e.target.value)))}
                  >
                    {[15, 20, 30, 45, 60, 90, 120].map((sec) => (
                      <option key={sec} value={sec}>{sec}s / player</option>
                    ))}
                  </select>
                  <button
                    disabled={busy}
                    onClick={() => runAction(() => AuctionAPI.resetTimer(auction.id))}
                    className="btn-ghost !py-1.5 !px-2.5 text-xs shrink-0"
                  >
                    Reset
                  </button>
                </div>
                <div className="grid grid-cols-2 gap-2">
                  <button
                    disabled={busy || !lot.highestTeamId}
                    onClick={() => runAction(() => AuctionAPI.sell(auction.id))}
                    className="inline-flex items-center justify-center gap-1.5 rounded-xl bg-emerald-600 hover:bg-emerald-500 disabled:opacity-40 px-3 py-2.5 text-xs font-extrabold text-white transition"
                  >
                    <CheckCircle2 className="w-4 h-4" /> Declare SOLD
                  </button>
                  <button
                    disabled={busy}
                    onClick={() => runAction(() => AuctionAPI.unsold(auction.id))}
                    className="inline-flex items-center justify-center gap-1.5 rounded-xl bg-red-600/80 hover:bg-red-500 disabled:opacity-40 px-3 py-2.5 text-xs font-extrabold text-white transition"
                  >
                    <XCircle className="w-4 h-4" /> Declare UNSOLD
                  </button>
                </div>
                {auction.aiDraftModeEnabled && (
                  <button
                    disabled={busy}
                    onClick={handleAiDraft}
                    className="btn-ghost w-full text-xs !border-violet-500/50 text-violet-300"
                  >
                    <Bot className="w-4 h-4" /> Execute AI Draft Assignment
                  </button>
                )}
              </div>
            )}
          </div>
        </div>
      ) : (
        <div className="broadcast-card p-10 text-center space-y-4">
          <Trophy className="w-12 h-12 text-amber-400 mx-auto" />
          <div className="font-display text-3xl font-extrabold uppercase">
            {auction.queuedCount > 0 ? 'Lot Closed — Ready for Next Player' : 'Auction Completed'}
          </div>
          {isAdmin && auction.queuedCount > 0 && (
            <button
              disabled={busy}
              onClick={() => runAction(() => AuctionAPI.nextPlayer(auction.id))}
              className="btn-primary !px-6 !py-3"
            >
              <SkipForward className="w-5 h-5" /> Introduce Next Player
            </button>
          )}
        </div>
      )}

      {/* BOTTOM STRIP: All 12 Teams Purse + Recent Bid History */}
      <div className="grid xl:grid-cols-12 gap-4">
        <div className="xl:col-span-8 broadcast-card p-4">
          <div className="text-xs font-bold uppercase tracking-wider text-slate-400 mb-3">
            Participating PKL Franchises ({auction.teams.length})
          </div>
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-2.5">
            {auction.teams.map((t) => {
              const isLeading = lot?.highestTeamId === t.id;
              return (
                <div
                  key={t.id}
                  className={`p-2.5 rounded-xl border transition ${
                    isLeading
                      ? 'bg-orange-500/15 border-orange-400 shadow-glowOrange'
                      : 'bg-navy-950/70 border-slate-800'
                  }`}
                >
                  <div className="flex items-center justify-between">
                    <span className="font-bold text-xs truncate">{t.teamName}</span>
                    <span
                      className="w-2.5 h-2.5 rounded-full shrink-0"
                      style={{ background: t.primaryColor }}
                    />
                  </div>
                  <div className="flex items-baseline justify-between mt-1.5">
                    <span className="font-display text-lg font-extrabold text-emerald-300 leading-none">
                      {formatInrLakhs(t.remainingPurse)}
                    </span>
                    <span className="text-[10px] text-slate-400">
                      {t.squadSize}/{t.maxSquadSize} • F:{t.foreignPlayersCount ?? 0}/{t.maxForeignPlayers ?? 4} • IND:{t.indianPlayersCount ?? 0}
                    </span>
                  </div>
                </div>
              );
            })}
          </div>
        </div>

        <div className="xl:col-span-4 broadcast-card p-4">
          <div className="text-xs font-bold uppercase tracking-wider text-slate-400 mb-3">
            Recent Bid History
          </div>
          <div className="space-y-1.5 max-h-56 overflow-y-auto pr-1">
            {auction.recentBids.length === 0 ? (
              <div className="text-xs text-slate-500 py-6 text-center">No bids placed yet.</div>
            ) : (
              auction.recentBids.map((b) => (
                <div
                  key={b.id}
                  className="px-3 py-2 rounded-lg bg-navy-950/75 border border-slate-800 flex items-center justify-between text-xs"
                >
                  <div className="min-w-0">
                    <span className="font-bold text-white">{b.teamShortCode}</span>
                    <span className="text-slate-400"> on {b.playerName}</span>
                  </div>
                  <span className="font-bold text-orange-300 shrink-0 ml-2">
                    {formatInrLakhs(b.amount)}
                  </span>
                </div>
              ))
            )}
          </div>
        </div>
      </div>
    </div>
  );
}

