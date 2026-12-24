import React, { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import {
  Copy,
  Check,
  Crown,
  Users,
  Shield,
  Gavel,
  Timer,
  Play,
  Pause,
  SkipForward,
  CheckCircle2,
  XCircle,
  Square,
  UserMinus,
  Send,
  AlertCircle,
  LogOut,
  Trophy,
  MessageSquare,
  Share2,
  MessageCircle,
} from 'lucide-react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer } from 'recharts';
import { RoomAPI, getWsEndpoint } from '../api/client';
import { useAuth } from '../context/AuthContext';
import PlayerAvatar from '../components/PlayerAvatar';
import { ProvenanceBadge, RatingBadge, RatingBar, RatingGauge } from '../components/RatingGauge';
import { formatInrLakhs, getInitials, getPositionStyle } from '../utils/format';

export default function MultiplayerRoomPage() {
  const { code } = useParams();
  const roomCode = (code || '').toUpperCase();
  const { user, loading: authLoading } = useAuth();
  const navigate = useNavigate();

  const [room, setRoom] = useState(null);
  const [chats, setChats] = useState([]);
  const [chatInput, setChatInput] = useState('');
  const [customBid, setCustomBid] = useState('');
  const [joinName, setJoinName] = useState('');
  const [joinTeamId, setJoinTeamId] = useState('');
  const [singleTeamId, setSingleTeamId] = useState('');
  const [countdown, setCountdown] = useState(0);
  const [wsConnected, setWsConnected] = useState(false);
  const [copied, setCopied] = useState(false);
  const [banner, setBanner] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const chatEndRef = useRef(null);

  const loadAndReconnect = useCallback(async () => {
    try {
      const state = await RoomAPI.getState(roomCode);
      setRoom(state);
      setChats(state.chatMessages || []);
      if (user) {
        const isMember = state.participants.some((p) => p.userId === user.id);
        if (isMember) {
          RoomAPI.reconnect(roomCode).then((s) => {
            setRoom(s);
            setChats(s.chatMessages || []);
          }).catch(() => {});
        }
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Room not found.');
    }
  }, [roomCode, user]);

  useEffect(() => {
    if (!authLoading) loadAndReconnect();
  }, [authLoading, loadAndReconnect]);

  // Default team dropdown for single-player mode
  useEffect(() => {
    if (room?.gameMode === 'SINGLE_PLAYER' && room.teams?.length && !singleTeamId) {
      setSingleTeamId(String(room.teams[0].teamId));
    }
  }, [room, singleTeamId]);

  // Real-time STOMP WebSocket sync for room state + chat
  useEffect(() => {
    if (!roomCode) return;
    const stomp = new Client({
      webSocketFactory: () => new SockJS(getWsEndpoint()),
      reconnectDelay: 3500,
      onConnect: () => {
        setWsConnected(true);
        stomp.subscribe(`/topic/room/${roomCode}`, (frame) => {
          try {
            const evt = JSON.parse(frame.body);
            if (evt.payload) {
              setRoom(evt.payload);
              if (evt.payload.chatMessages) setChats(evt.payload.chatMessages);
            }
            if (evt.message) {
              setBanner(evt.message);
              setTimeout(() => setBanner(null), 4500);
            }
          } catch {}
        });
        stomp.subscribe(`/topic/room/${roomCode}/chat`, (frame) => {
          try {
            const msg = JSON.parse(frame.body);
            setChats((prev) => (prev.some((m) => m.id === msg.id) ? prev : [...prev.slice(-79), msg]));
          } catch {}
        });
      },
      onDisconnect: () => setWsConnected(false),
      onStompError: () => setWsConnected(false),
    });
    stomp.activate();
    return () => {
      stomp.deactivate();
      setWsConnected(false);
    };
  }, [roomCode]);

  // Fallback polling when WS disconnected
  useEffect(() => {
    if (wsConnected || !roomCode) return;
    const id = setInterval(() => {
      RoomAPI.getState(roomCode)
        .then((s) => {
          setRoom(s);
          setChats(s.chatMessages || []);
        })
        .catch(() => {});
    }, 5000);
    return () => clearInterval(id);
  }, [wsConnected, roomCode]);

  // Countdown timer
  useEffect(() => {
    const endsAt = room?.currentLot?.lotEndsAt;
    if (!endsAt || room?.status !== 'LIVE') {
      setCountdown(0);
      return;
    }
    const tick = () => setCountdown(Math.max(0, Math.round((new Date(endsAt).getTime() - Date.now()) / 1000)));
    tick();
    const id = setInterval(tick, 1000);
    return () => clearInterval(id);
  }, [room?.currentLot?.lotEndsAt, room?.status]);

  useEffect(() => {
    chatEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [chats.length]);

  // Auto-navigate all participants to AI Final Results when auction completes
  useEffect(() => {
    if (room?.status === 'COMPLETED') {
      const t = setTimeout(() => {
        navigate(`/rooms/${roomCode}/results`);
      }, 1400);
      return () => clearTimeout(t);
    }
  }, [room?.status, roomCode, navigate]);

  const act = async (fn) => {
    setError('');
    setBusy(true);
    try {
      const updated = await fn();
      if (updated?.roomCode) {
        setRoom(updated);
        if (updated.chatMessages) setChats(updated.chatMessages);
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Action rejected by server.');
    } finally {
      setBusy(false);
    }
  };

  const inviteUrl = `${window.location.origin}/join/${roomCode}`;
  const shareText = `Join my PKL Auction!\nRoom Code: ${roomCode}\nJoin here: ${inviteUrl}`;
  const whatsappUrl = `https://wa.me/?text=${encodeURIComponent(shareText)}`;

  const copyInvite = async () => {
    if (navigator.share) {
      try {
        await navigator.share({ title: 'Join my PKL Auction!', text: shareText, url: inviteUrl });
        return;
      } catch {}
    }
    navigator.clipboard?.writeText(inviteUrl);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  const handleQuickJoin = async (e) => {
    e.preventDefault();
    setError('');
    const finalName = (joinName || user?.fullName || '').trim();
    if (!finalName) {
      setError('Enter your display name to join.');
      return;
    }
    if (!joinTeamId) {
      setError('Select an available PKL team.');
      return;
    }
    setBusy(true);
    try {
      const res = await RoomAPI.quickJoin(roomCode, {
        displayName: finalName,
        teamId: Number(joinTeamId),
      });
      if (res.token) {
        localStorage.setItem('pkl_token', res.token);
        window.location.href = `/rooms/${roomCode}`;
      } else {
        setRoom(res.room);
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to join room.');
    } finally {
      setBusy(false);
    }
  };

  const handleChatSend = async (e) => {
    e.preventDefault();
    if (!chatInput.trim()) return;
    setError('');
    try {
      await RoomAPI.sendChat(roomCode, chatInput.trim());
      setChatInput('');
    } catch (err) {
      setError(err.response?.data?.message || 'Could not send message.');
    }
  };

  if (!room) {
    return (
      <div className="py-20 text-center space-y-3 text-slate-400">
        {error ? (
          <>
            <AlertCircle className="w-8 h-8 text-red-400 mx-auto" />
            <div className="text-red-300">{error}</div>
            <Link to="/multiplayer" className="btn-ghost text-xs">
              Back to Multiplayer Arena
            </Link>
          </>
        ) : (
          'Connecting to room...'
        )}
      </div>
    );
  }

  const me = user ? room.participants.find((p) => p.userId === user.id) : null;
  const isHost = Boolean(user && room.hostUserId === user.id);
  const myTeam = me?.teamId ? room.teams.find((t) => t.teamId === me.teamId) : null;
  const activeBidTeamId = room.gameMode === 'SINGLE_PLAYER' ? Number(singleTeamId) : me?.teamId;
  const activeBidTeam = activeBidTeamId ? room.teams.find((t) => t.teamId === activeBidTeamId) : null;

  const canStart =
    room.gameMode === 'SINGLE_PLAYER' ||
    (room.participants.length >= 2 &&
      room.participants.every((p) => p.teamId && p.ready));

  const lot = room.currentLot;
  const player = lot?.player;
  const stats = player?.latestStats || {};
  const rating = player?.rating || {};
  const pred = player?.prediction || {};
  const pos = getPositionStyle(player?.position);

  const minNextBid = lot
    ? lot.highestTeamId
      ? Number(lot.currentBid) + Number(room.minBidIncrement)
      : Number(lot.basePrice)
    : 0;

  return (
    <div className="space-y-4">
      {/* Room Header Strip */}
      <div className="broadcast-card px-4 py-3 flex flex-wrap items-center justify-between gap-3 border-orange-500/30">
        <div className="flex items-center gap-3">
          <div className="px-3 py-1.5 rounded-xl bg-navy-950 border border-orange-500/50 font-display text-2xl font-extrabold tracking-[0.18em] text-orange-300 leading-none">
            {room.roomCode}
          </div>
          <div>
            <div className="flex items-center gap-2">
              <h1 className="font-display text-2xl font-extrabold uppercase tracking-wide leading-none">
                {room.roomName}
              </h1>
              <span className="px-2 py-0.5 rounded-full text-[10px] font-extrabold bg-sky-500/20 text-sky-300 border border-sky-500/40">
                {room.status}
              </span>
            </div>
            <div className="text-[11px] text-slate-400 mt-0.5">
              Host: <b className="text-white">{room.hostName}</b> • {room.gameMode.replace(/_/g, ' ')} •{' '}
              {room.participants.length}/{room.maxParticipants} players • Purse {formatInrLakhs(room.initialPurse)}
            </div>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <Link to={`/rooms/${roomCode}/results`} className="btn-ghost !py-1.5 text-xs !border-amber-500/40 text-amber-300">
            <Trophy className="w-3.5 h-3.5" /> AI Rankings
          </Link>
          <button onClick={copyInvite} className="btn-primary !py-1.5 text-xs">
            {copied ? <Check className="w-3.5 h-3.5" /> : <Share2 className="w-3.5 h-3.5" />}
            {copied ? 'Copied!' : 'Share'}
          </button>
          <a
            href={whatsappUrl}
            target="_blank"
            rel="noreferrer"
            className="inline-flex items-center gap-1 rounded-xl bg-emerald-600 hover:bg-emerald-500 px-3 py-1.5 text-xs font-bold text-white transition"
          >
            <MessageCircle className="w-3.5 h-3.5" /> WhatsApp
          </a>
          <span
            className={`px-2.5 py-1 rounded-full text-[11px] font-bold border ${
              wsConnected
                ? 'bg-emerald-500/15 text-emerald-300 border-emerald-500/40'
                : 'bg-amber-500/15 text-amber-300 border-amber-500/40'
            }`}
          >
            {wsConnected ? 'Live Sync' : 'Reconnecting...'}
          </span>
          {me && (
            <button
              onClick={async () => {
                await RoomAPI.leave(roomCode).catch(() => {});
                navigate('/multiplayer');
              }}
              className="btn-ghost !py-1.5 text-xs"
            >
              <LogOut className="w-3.5 h-3.5" /> Leave
            </button>
          )}
        </div>
      </div>

      {/* Instant Friend Join Card (no login/registration required!) */}
      {!me && room.status === 'LOBBY' && (
        <form onSubmit={handleQuickJoin} className="broadcast-card p-5 space-y-4 border-sky-500/50">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <div className="font-display text-2xl font-extrabold uppercase text-white">
                Join {room.hostName}&apos;s PKL Auction ({room.roomCode})
              </div>
              <div className="text-xs text-slate-400">
                Enter your display name & pick an available PKL team — no account needed!
              </div>
            </div>
            <span className="px-2.5 py-1 rounded-full bg-emerald-500/15 border border-emerald-500/40 text-xs font-bold text-emerald-300">
              Purse: {formatInrLakhs(room.initialPurse)} / team
            </span>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-2.5">
            {room.teams.map((t) => {
              const taken = !room.sharedTeamMode && Boolean(t.controllerUserId);
              const selected = String(joinTeamId) === String(t.teamId);
              return (
                <button
                  key={t.teamId}
                  type="button"
                  disabled={taken}
                  onClick={() => setJoinTeamId(String(t.teamId))}
                  className={`p-2.5 rounded-xl border text-left transition ${
                    selected
                      ? 'bg-sky-500/20 border-sky-400 shadow-glowBlue'
                      : taken
                      ? 'bg-navy-950/40 border-slate-800 opacity-45 cursor-not-allowed'
                      : 'bg-navy-950/80 border-slate-800 hover:border-orange-400/60'
                  }`}
                >
                  <div className="flex items-center gap-2">
                    <span
                      className="w-7 h-7 rounded-lg flex items-center justify-center font-display text-xs font-extrabold text-white shrink-0"
                      style={{ background: t.primaryColor }}
                    >
                      {t.shortCode}
                    </span>
                    <div className="min-w-0">
                      <div className="font-bold text-xs truncate">{t.teamName}</div>
                      <div className="text-[10px] text-slate-400 truncate">
                        {taken ? `Taken (${t.controllerName})` : 'Available'}
                      </div>
                    </div>
                  </div>
                </button>
              );
            })}
          </div>

          <div className="flex flex-col sm:flex-row gap-3">
            <input
              required
              maxLength={40}
              className="input-dark"
              placeholder="Your display name (e.g. Sudhan)"
              value={joinName}
              onChange={(e) => setJoinName(e.target.value)}
            />
            <button type="submit" disabled={busy || !joinTeamId} className="btn-primary !px-6 shrink-0">
              {busy ? 'Joining...' : 'Join Lobby'}
            </button>
          </div>
        </form>
      )}
      {!me && room.status !== 'LOBBY' && (
        <div className="broadcast-glass p-4 text-sm text-amber-200">
          This auction has already started (status: <b>{room.status}</b>). You can watch live or view{' '}
          <Link to={`/rooms/${roomCode}/results`} className="text-sky-400 underline font-bold">
            AI Team Rankings
          </Link>.
        </div>
      )}

      {banner && (
        <div className="px-4 py-2 rounded-xl bg-gradient-to-r from-orange-500/20 to-sky-500/20 border border-orange-400/40 text-sm font-bold text-white animate-player-enter">
          {banner}
        </div>
      )}

      {error && (
        <div className="px-4 py-2.5 rounded-xl bg-red-500/15 border border-red-500/40 text-red-300 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" /> {error}
        </div>
      )}

      {/* ==================== LOBBY VIEW ==================== */}
      {room.status === 'LOBBY' && (
        <div className="grid xl:grid-cols-12 gap-5">
          {/* Left: Participants & Team Picker */}
          <div className="xl:col-span-8 space-y-5">
            {/* Joined Friends */}
            <div className="broadcast-card p-5 space-y-4">
              <div className="flex items-center justify-between">
                <h2 className="font-bold text-base flex items-center gap-2">
                  <Users className="w-5 h-5 text-sky-400" /> Lobby Participants ({room.participants.length}/{room.maxParticipants})
                </h2>
                {me && (
                  <button
                    disabled={busy || (!me.ready && !me.teamId)}
                    onClick={() => act(() => RoomAPI.setReady(roomCode, !me.ready))}
                    className={me.ready ? 'btn-ghost !py-1.5 text-xs !border-emerald-500/50 text-emerald-300' : 'btn-primary !py-1.5 text-xs'}
                  >
                    <CheckCircle2 className="w-4 h-4" />
                    {me.ready ? 'Ready! (Click to Unready)' : 'Mark Ready'}
                  </button>
                )}
              </div>

              <div className="grid sm:grid-cols-2 gap-3">
                {room.participants.map((p) => (
                  <div
                    key={p.id}
                    className="p-3.5 rounded-xl bg-navy-950/80 border border-slate-800 flex items-center justify-between gap-3"
                  >
                    <div className="flex items-center gap-3 min-w-0">
                      <div className="relative w-11 h-11 rounded-xl bg-gradient-to-br from-blue-600 to-sky-500 flex items-center justify-center font-display font-extrabold text-lg text-white shrink-0">
                        {getInitials(p.displayName)}
                        <span
                          className={`absolute -bottom-0.5 -right-0.5 w-3 h-3 rounded-full border-2 border-navy-950 ${
                            p.connected ? 'bg-emerald-400' : 'bg-slate-500'
                          }`}
                        />
                      </div>
                      <div className="min-w-0">
                        <div className="font-bold text-sm truncate flex items-center gap-1.5">
                          {p.displayName}
                          {p.host && <Crown className="w-3.5 h-3.5 text-amber-400 shrink-0" />}
                        </div>
                        <div className="text-[11px] text-slate-400 truncate">
                          {p.teamName ? (
                            <span className="text-sky-300 font-semibold">{p.teamName}</span>
                          ) : (
                            'Choosing team...'
                          )}
                        </div>
                      </div>
                    </div>
                    <div className="flex items-center gap-2 shrink-0">
                      <span
                        className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                          p.ready
                            ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                            : 'bg-amber-500/15 text-amber-300 border border-amber-500/30'
                        }`}
                      >
                        {p.ready ? 'READY' : 'WAITING'}
                      </span>
                      {isHost && !p.host && (
                        <button
                          title="Remove participant"
                          onClick={() => act(() => RoomAPI.kick(roomCode, p.id))}
                          className="p-1.5 rounded-lg text-red-400 hover:bg-red-500/15"
                        >
                          <UserMinus className="w-4 h-4" />
                        </button>
                      )}
                    </div>
                  </div>
                ))}
              </div>

              {isHost && (
                <div className="pt-3 border-t border-slate-800 flex flex-wrap items-center justify-between gap-3">
                  <div className="text-xs text-slate-400">
                    {canStart
                      ? 'All conditions met — ready to launch!'
                      : 'Need 2+ participants, each with a team selected and marked Ready.'}
                  </div>
                  <button
                    disabled={busy || !canStart}
                    onClick={() => act(() => RoomAPI.start(roomCode))}
                    className="btn-primary"
                  >
                    <Play className="w-4 h-4" /> Start Multiplayer Auction
                  </button>
                </div>
              )}
            </div>

            {/* PKL Team Selector */}
            <div className="broadcast-card p-5 space-y-3">
              <div className="flex items-center justify-between">
                <h2 className="font-bold text-base flex items-center gap-2">
                  <Shield className="w-5 h-5 text-orange-400" /> Select Your PKL Team
                </h2>
                <span className="text-[11px] text-slate-400">
                  {room.sharedTeamMode ? 'Shared team mode ON' : 'One owner per team'}
                </span>
              </div>
              <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
                {room.teams.map((t) => {
                  const isMine = me?.teamId === t.teamId;
                  const takenByOther = !room.sharedTeamMode && t.controllerUserId && t.controllerUserId !== user?.id;
                  return (
                    <button
                      key={t.teamId}
                      disabled={!me || busy || takenByOther}
                      onClick={() => act(() => RoomAPI.selectTeam(roomCode, t.teamId))}
                      className={`p-3 rounded-xl border text-left transition ${
                        isMine
                          ? 'bg-sky-500/20 border-sky-400 shadow-glowBlue'
                          : takenByOther
                          ? 'bg-navy-950/40 border-slate-800 opacity-50 cursor-not-allowed'
                          : 'bg-navy-950/80 border-slate-800 hover:border-orange-400/60'
                      }`}
                    >
                      <div className="flex items-center gap-2">
                        <span
                          className="w-7 h-7 rounded-lg flex items-center justify-center font-display text-xs font-extrabold text-white shrink-0"
                          style={{ background: t.primaryColor }}
                        >
                          {t.shortCode}
                        </span>
                        <span className="font-bold text-xs truncate">{t.teamName}</span>
                      </div>
                      <div className="text-[10px] text-slate-400 mt-1.5 truncate">
                        {isMine
                          ? '✓ Your Team'
                          : takenByOther
                          ? `Taken by ${t.controllerName}`
                          : `Available • ${formatInrLakhs(t.remainingPurse)}`}
                      </div>
                    </button>
                  );
                })}
              </div>
            </div>
          </div>

          {/* Right: Chat Panel */}
          <div className="xl:col-span-4 broadcast-card p-4 flex flex-col h-[560px]">
            <h2 className="font-bold text-sm flex items-center gap-2 mb-3">
              <MessageSquare className="w-4 h-4 text-sky-400" /> Room Chat & Alerts
            </h2>
            <div className="flex-1 overflow-y-auto space-y-2 pr-1">
              {chats.map((m) => (
                <div
                  key={m.id}
                  className={`p-2 rounded-lg text-xs ${
                    m.messageType === 'SYSTEM'
                      ? 'bg-amber-500/10 border border-amber-500/25 text-amber-200'
                      : 'bg-navy-950/85 border border-slate-800 text-slate-200'
                  }`}
                >
                  {m.messageType === 'CHAT' && (
                    <span className="font-bold text-sky-300 mr-1.5">{m.senderName}:</span>
                  )}
                  <span>{m.content}</span>
                </div>
              ))}
              <div ref={chatEndRef} />
            </div>
            {me && room.chatEnabled && (
              <form onSubmit={handleChatSend} className="flex gap-2 mt-3">
                <input
                  maxLength={300}
                  className="input-dark text-xs"
                  placeholder="Say hi to your friends..."
                  value={chatInput}
                  onChange={(e) => setChatInput(e.target.value)}
                />
                <button type="submit" className="btn-blue !px-3">
                  <Send className="w-4 h-4" />
                </button>
              </form>
            )}
          </div>
        </div>
      )}

      {/* ==================== LIVE / PAUSED / COMPLETED VIEW ==================== */}
      {room.status !== 'LOBBY' && (
        <>
          <div className="grid xl:grid-cols-12 gap-4">
            {/* LEFT: Current Player */}
            <div className="xl:col-span-3 broadcast-card p-4 space-y-3 border-orange-500/25">
              {lot && player ? (
                <>
                  <div className="flex items-center justify-between text-[11px] font-bold uppercase text-slate-400">
                    <span>Lot #{lot.lotOrder} / {room.totalLots}</span>
                    <div className="flex items-center gap-1.5">
                      {player.nationality && player.nationality.trim().toLowerCase() !== 'india' && (
                        <span className="px-2 py-0.5 rounded-full bg-violet-500/25 border border-violet-400/50 text-violet-200 text-[10px] font-extrabold">
                          FOREIGN • {player.nationality}
                        </span>
                      )}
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
                  <div>
                    <h2 className="font-display text-3xl font-extrabold uppercase leading-tight">
                      {player.playerName}
                    </h2>
                    <div className="text-xs text-slate-400">
                      Age {player.age} • {player.nationality} • {player.previousTeam}
                    </div>
                  </div>
                  <div className="flex items-center justify-between pt-2 border-t border-slate-800">
                    <RatingGauge value={rating.overallRating} size={68} />
                    <div className="text-right space-y-1">
                      <RatingBadge score={rating.overallRating} />
                      <div>
                        <ProvenanceBadge source={player.dataSource} />
                      </div>
                    </div>
                  </div>
                </>
              ) : (
                <div className="py-12 text-center space-y-2">
                  <Trophy className="w-10 h-10 text-amber-400 mx-auto" />
                  <div className="font-display text-2xl font-extrabold uppercase">
                    {room.status === 'COMPLETED' ? 'Auction Completed' : 'Ready for Next Lot'}
                  </div>
                </div>
              )}
            </div>

            {/* CENTER: Stats + Bid Stage + Host Controls */}
            <div className="xl:col-span-5 broadcast-card p-4 space-y-4">
              {lot && player && (
                <>
                  <div className="flex items-center justify-between">
                    <div className="text-xs font-bold uppercase text-slate-400">
                      Base: <b className="text-white">{formatInrLakhs(lot.basePrice)}</b> • Inc:{' '}
                      <b className="text-sky-300">+{formatInrLakhs(room.minBidIncrement)}</b>
                    </div>
                    <div
                      className={`inline-flex items-center gap-1 px-3 py-1 rounded-full font-display text-lg font-extrabold border ${
                        countdown <= 0
                          ? 'bg-red-600/30 text-red-200 border-red-400/70'
                          : countdown <= 10
                          ? 'bg-red-500/20 text-red-300 border-red-500/50 animate-pulse'
                          : 'bg-navy-950 text-sky-300 border-sky-500/40'
                      }`}
                    >
                      <Timer className="w-4 h-4" /> {countdown <= 0 ? 'TIME UP' : `${countdown}s`}
                      <span className="text-[10px] font-sans text-slate-400">/ {room.timerSeconds}s</span>
                    </div>
                  </div>

                  <div className="p-4 rounded-2xl bg-gradient-to-br from-orange-500/20 via-navy-950 to-navy-900 border border-orange-500/45 text-center">
                    <div className="text-[10px] font-bold uppercase tracking-[0.2em] text-orange-300">
                      Highest Valid Bid
                    </div>
                    <div className="font-display text-5xl font-extrabold text-white leading-tight">
                      {lot.highestTeamId ? formatInrLakhs(lot.currentBid) : 'NO BIDS'}
                    </div>
                    <div className="text-sm font-bold text-amber-300">
                      {lot.highestTeamName || 'Opening at Base Price'}
                    </div>
                  </div>

                  <div className="grid grid-cols-2 gap-3 items-center">
                    <div className="space-y-2">
                      <RatingBar label="Raid Rating" value={rating.raidRating} color="#F97316" />
                      <RatingBar label="Defense Rating" value={rating.defenseRating} color="#38BDF8" />
                      <RatingBar label="Consistency" value={rating.consistencyRating} color="#10B981" />
                    </div>
                    <div className="h-32 bg-navy-950/60 rounded-xl p-2 border border-slate-800">
                      <ResponsiveContainer width="100%" height="100%">
                        <BarChart
                          data={[
                            { n: 'Raid', v: stats.totalRaidPoints || 0 },
                            { n: 'Tackle', v: stats.totalTacklePoints || 0 },
                          ]}
                        >
                          <XAxis dataKey="n" stroke="#94A3B8" fontSize={10} />
                          <YAxis stroke="#94A3B8" fontSize={10} />
                          <Tooltip contentStyle={{ backgroundColor: '#070F22', borderColor: '#334155' }} />
                          <Bar dataKey="v" fill="#F97316" radius={[5, 5, 0, 0]} />
                        </BarChart>
                      </ResponsiveContainer>
                    </div>
                  </div>

                  <div className="p-2.5 rounded-xl bg-violet-500/10 border border-violet-500/30 text-xs flex items-center justify-between">
                    <span className="text-violet-300 font-bold">AI Predicted Price</span>
                    <span className="font-display text-xl font-extrabold text-white">
                      {formatInrLakhs(pred.predictedPrice)}
                    </span>
                  </div>

                  {/* Own-Team Bidding Controls */}
                  {room.status === 'LIVE' && (
                    <div className="space-y-2 pt-1">
                      {room.gameMode === 'SINGLE_PLAYER' && (
                        <select
                          className="input-dark text-xs"
                          value={singleTeamId}
                          onChange={(e) => setSingleTeamId(e.target.value)}
                        >
                          {room.teams.map((t) => (
                            <option key={t.teamId} value={t.teamId}>
                              {t.teamName} ({formatInrLakhs(t.remainingPurse)} left)
                            </option>
                          ))}
                        </select>
                      )}
                      {activeBidTeam ? (
                        <>
                          <div className="grid grid-cols-2 gap-2">
                            <button
                              disabled={busy || countdown <= 0}
                              onClick={() =>
                                act(() =>
                                  RoomAPI.placeBid(roomCode, {
                                    auctionPlayerId: lot.id,
                                    teamId: activeBidTeam.teamId,
                                    amount: minNextBid,
                                  })
                                )
                              }
                              className="btn-primary text-xs disabled:opacity-40"
                            >
                              <Gavel className="w-4 h-4" /> Bid {formatInrLakhs(minNextBid)}
                            </button>
                            <button
                              disabled={busy || countdown <= 0}
                              onClick={() =>
                                act(() =>
                                  RoomAPI.placeBid(roomCode, {
                                    auctionPlayerId: lot.id,
                                    teamId: activeBidTeam.teamId,
                                    amount: minNextBid + Number(room.minBidIncrement),
                                  })
                                )
                              }
                              className="btn-blue text-xs disabled:opacity-40"
                            >
                              Jump {formatInrLakhs(minNextBid + Number(room.minBidIncrement))}
                            </button>
                          </div>
                          <div className="flex gap-2">
                            <input
                              type="number"
                              min={minNextBid}
                              placeholder={`Custom ₹L for ${activeBidTeam.shortCode}`}
                              className="input-dark text-xs"
                              value={customBid}
                              onChange={(e) => setCustomBid(e.target.value)}
                            />
                            <button
                              disabled={busy || !customBid || countdown <= 0}
                              onClick={() => {
                                act(() =>
                                  RoomAPI.placeBid(roomCode, {
                                    auctionPlayerId: lot.id,
                                    teamId: activeBidTeam.teamId,
                                    amount: Number(customBid),
                                  })
                                );
                                setCustomBid('');
                              }}
                              className="btn-ghost text-xs disabled:opacity-40"
                            >
                              Bid
                            </button>
                          </div>
                        </>
                      ) : (
                        <div className="text-xs text-slate-400 text-center p-2 rounded-xl bg-navy-950">
                          Spectating — no team assigned.
                        </div>
                      )}
                    </div>
                  )}
                </>
              )}

              {/* Host Controls */}
              {isHost && room.status !== 'COMPLETED' && (
                <div className="pt-3 border-t border-slate-800 space-y-2">
                  <div className="text-[10px] font-bold uppercase tracking-wider text-amber-300 flex items-center gap-1">
                    <Crown className="w-3.5 h-3.5" /> Host Controls
                  </div>
                  <div className="flex items-center gap-2 text-xs">
                    <span className="text-slate-400 shrink-0 flex items-center gap-1">
                      <Timer className="w-3.5 h-3.5" /> Bid Time:
                    </span>
                    <select
                      className="input-dark !py-1.5 text-xs"
                      disabled={busy}
                      value={room.timerSeconds}
                      onChange={(e) => act(() => RoomAPI.updateTimer(roomCode, Number(e.target.value)))}
                    >
                      {[15, 20, 30, 45, 60, 90, 120].map((sec) => (
                        <option key={sec} value={sec}>{sec}s / player</option>
                      ))}
                    </select>
                    {lot && (
                      <button
                        disabled={busy}
                        onClick={() => act(() => RoomAPI.resetTimer(roomCode))}
                        className="btn-ghost !py-1.5 !px-2.5 text-xs shrink-0"
                      >
                        Reset
                      </button>
                    )}
                  </div>
                  <div className="grid grid-cols-2 sm:grid-cols-3 gap-2 text-xs">
                    {lot ? (
                      <>
                        <button
                          disabled={busy || !lot.highestTeamId}
                          onClick={() => act(() => RoomAPI.sell(roomCode))}
                          className="rounded-xl bg-emerald-600 hover:bg-emerald-500 disabled:opacity-40 py-2 font-bold text-white flex items-center justify-center gap-1"
                        >
                          <CheckCircle2 className="w-3.5 h-3.5" /> SOLD
                        </button>
                        <button
                          disabled={busy}
                          onClick={() => act(() => RoomAPI.unsold(roomCode))}
                          className="rounded-xl bg-red-600/85 hover:bg-red-500 disabled:opacity-40 py-2 font-bold text-white flex items-center justify-center gap-1"
                        >
                          <XCircle className="w-3.5 h-3.5" /> UNSOLD
                        </button>
                        <button
                          disabled={busy || Boolean(lot.highestTeamId)}
                          onClick={() => act(() => RoomAPI.skip(roomCode))}
                          className="btn-ghost !py-2 text-xs"
                        >
                          <SkipForward className="w-3.5 h-3.5" /> Skip
                        </button>
                      </>
                    ) : (
                      <button
                        disabled={busy}
                        onClick={() => act(() => RoomAPI.nextPlayer(roomCode))}
                        className="btn-primary col-span-2 !py-2 text-xs"
                      >
                        <SkipForward className="w-3.5 h-3.5" /> Next Player
                      </button>
                    )}

                    {room.status === 'LIVE' ? (
                      <button
                        disabled={busy}
                        onClick={() => act(() => RoomAPI.pause(roomCode))}
                        className="btn-ghost !py-2 text-xs"
                      >
                        <Pause className="w-3.5 h-3.5" /> Pause
                      </button>
                    ) : (
                      <button
                        disabled={busy}
                        onClick={() => act(() => RoomAPI.resume(roomCode))}
                        className="btn-blue !py-2 text-xs"
                      >
                        <Play className="w-3.5 h-3.5" /> Resume
                      </button>
                    )}
                    <button
                      disabled={busy}
                      onClick={async () => {
                        setError('');
                        setBusy(true);
                        try {
                          const ended = await RoomAPI.end(roomCode, false);
                          setRoom(ended);
                        } catch (err) {
                          const msg = err.response?.data?.message || 'Squad validation failed.';
                          setError(msg);
                          if (window.confirm(`${msg}\n\nDo you want to FORCE END early? (Incomplete teams will be marked INVALID in the final report.)`)) {
                            const forced = await RoomAPI.end(roomCode, true).catch(() => null);
                            if (forced) setRoom(forced);
                          }
                        } finally {
                          setBusy(false);
                        }
                      }}
                      className="btn-ghost !py-2 text-xs text-red-300 !border-red-500/40"
                    >
                      <Square className="w-3.5 h-3.5" /> End
                    </button>
                  </div>
                </div>
              )}
            </div>

            {/* RIGHT: My Team Card + Chat */}
            <div className="xl:col-span-4 space-y-4">
              {myTeam && (
                <div className="broadcast-card p-4 border-sky-500/35 space-y-2.5">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center gap-2.5">
                      <span
                        className="w-9 h-9 rounded-xl flex items-center justify-center font-display text-sm font-extrabold text-white"
                        style={{ background: myTeam.primaryColor }}
                      >
                        {myTeam.shortCode}
                      </span>
                      <div>
                        <div className="text-[10px] uppercase text-sky-400 font-bold">Your Team</div>
                        <div className="font-bold text-sm">{myTeam.teamName}</div>
                      </div>
                    </div>
                    <div className="text-right">
                      <div className="text-[10px] text-slate-400">Purse Left</div>
                      <div className="font-display text-2xl font-extrabold text-emerald-300 leading-none">
                        {formatInrLakhs(myTeam.remainingPurse)}
                      </div>
                    </div>
                  </div>
                  <div className="grid grid-cols-3 gap-2 text-center text-[11px] bg-navy-950/75 rounded-xl p-2">
                    <div>
                      <div className="text-slate-500">Total</div>
                      <div className="font-bold text-white">{myTeam.squadSize} / {myTeam.maxSquadSize}</div>
                    </div>
                    <div>
                      <div className="text-slate-500">Foreign</div>
                      <div className={`font-bold ${myTeam.foreignPlayersCount >= myTeam.maxForeignPlayers ? 'text-red-300' : 'text-violet-300'}`}>
                        {myTeam.foreignPlayersCount} / {myTeam.maxForeignPlayers}
                      </div>
                    </div>
                    <div>
                      <div className="text-slate-500">Indian</div>
                      <div className="font-bold text-sky-300">{myTeam.indianPlayersCount}</div>
                    </div>
                    <div>
                      <div className="text-slate-500">Slots Left</div>
                      <div className="font-bold text-emerald-300">{myTeam.remainingSlots}</div>
                    </div>
                    <div>
                      <div className="text-slate-500">Min Req</div>
                      <div className="font-bold text-amber-300">{myTeam.minSquadSize} ({myTeam.minForeignPlayers}F)</div>
                    </div>
                    <div>
                      <div className="text-slate-500">Avg OVR</div>
                      <div className="font-bold text-white">{Number(myTeam.averageSquadRating).toFixed(1)}</div>
                    </div>
                  </div>
                  <div className={`text-[10px] font-bold px-2.5 py-1 rounded-lg border ${
                    myTeam.squadRuleValid
                      ? 'bg-emerald-500/15 border-emerald-500/35 text-emerald-300'
                      : 'bg-amber-500/10 border-amber-500/30 text-amber-200'
                  }`}>
                    {myTeam.squadRuleValid
                      ? '✓ Meets PKL Squad Rules (18–25 total, 2–4 foreign)'
                      : myTeam.missingRequirements?.join(' • ') || `Min ${myTeam.minSquadSize} players, ${myTeam.minForeignPlayers}–${myTeam.maxForeignPlayers} foreign`}
                  </div>
                </div>
              )}

              <div className="broadcast-card p-4 flex flex-col h-[340px]">
                <h2 className="font-bold text-xs uppercase tracking-wider text-slate-400 flex items-center gap-1.5 mb-2">
                  <MessageSquare className="w-3.5 h-3.5 text-sky-400" /> Live Room Chat & Events
                </h2>
                <div className="flex-1 overflow-y-auto space-y-1.5 pr-1">
                  {chats.map((m) => (
                    <div
                      key={m.id}
                      className={`p-2 rounded-lg text-[11px] ${
                        m.messageType === 'SYSTEM'
                          ? 'bg-amber-500/10 border border-amber-500/20 text-amber-200'
                          : 'bg-navy-950/85 border border-slate-800 text-slate-200'
                      }`}
                    >
                      {m.messageType === 'CHAT' && (
                        <span className="font-bold text-sky-300 mr-1">{m.senderName}:</span>
                      )}
                      {m.content}
                    </div>
                  ))}
                  <div ref={chatEndRef} />
                </div>
                {me && room.chatEnabled && (
                  <form onSubmit={handleChatSend} className="flex gap-2 mt-2">
                    <input
                      maxLength={300}
                      className="input-dark !py-1.5 text-xs"
                      placeholder="Message room..."
                      value={chatInput}
                      onChange={(e) => setChatInput(e.target.value)}
                    />
                    <button type="submit" className="btn-blue !px-3 !py-1.5">
                      <Send className="w-3.5 h-3.5" />
                    </button>
                  </form>
                )}
              </div>
            </div>
          </div>

          {/* Bottom: Isolated Room Teams Purse Board & Results */}
          <div className="broadcast-card p-4 space-y-3">
            <div className="text-xs font-bold uppercase tracking-wider text-slate-400">
              Room Franchise Standings ({room.soldCount} Sold • {room.unsoldCount} Unsold • {room.queuedCount} Left)
            </div>
            <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-2.5">
              {room.teams.map((t) => (
                <div
                  key={t.teamId}
                  className={`p-3 rounded-xl border ${
                    lot?.highestTeamId === t.teamId
                      ? 'bg-orange-500/15 border-orange-400'
                      : 'bg-navy-950/75 border-slate-800'
                  }`}
                >
                  <div className="flex items-center justify-between">
                    <div className="min-w-0">
                      <div className="font-bold text-xs truncate">{t.teamName}</div>
                      <div className="text-[10px] text-slate-400 truncate">
                        {t.controllerName || 'Unassigned'}
                      </div>
                    </div>
                    <div className="text-right">
                      <div className="font-display text-lg font-extrabold text-emerald-300 leading-none">
                        {formatInrLakhs(t.remainingPurse)}
                      </div>
                      <div className="text-[10px] text-slate-400">
                        {t.squadSize}/{t.maxSquadSize} • F:{t.foreignPlayersCount}/{t.maxForeignPlayers} • IND:{t.indianPlayersCount}
                      </div>
                      <div className={`text-[9px] font-bold ${t.squadRuleValid ? 'text-emerald-400' : 'text-amber-300'}`}>
                        {t.squadRuleValid ? 'VALID' : `Slots: ${t.remainingSlots} • Min ${t.minSquadSize}`}
                      </div>
                    </div>
                  </div>
                  {t.players?.length > 0 && (
                    <div className="mt-2 pt-2 border-t border-slate-800/70 text-[10px] text-slate-300 truncate">
                      {t.players.map((pl) => pl.playerName).join(', ')}
                    </div>
                  )}
                </div>
              ))}
            </div>
          </div>
        </>
      )}
    </div>
  );
}

