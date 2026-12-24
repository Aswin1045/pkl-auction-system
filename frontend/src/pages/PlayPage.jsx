import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  Lock,
  Globe,
  User,
  Share2,
  Copy,
  Check,
  MessageCircle,
  ArrowRight,
  AlertCircle,
  Wallet,
  Sparkles,
} from 'lucide-react';
import { RoomAPI, TeamAPI } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { formatInrLakhs } from '../utils/format';

export default function PlayPage() {
  const { user, login } = useAuth();
  const navigate = useNavigate();

  const [mode, setMode] = useState('PRIVATE_MULTIPLAYER');
  const [teams, setTeams] = useState([]);
  const [selectedTeamId, setSelectedTeamId] = useState(null);
  const [displayName, setDisplayName] = useState('');
  const [seasonPreset, setSeasonPreset] = useState('Season 12 Baseline (₹5 Cr)');
  const [publicRooms, setPublicRooms] = useState([]);
  const [createdRoom, setCreatedRoom] = useState(null);
  const [copiedCode, setCopiedCode] = useState(false);
  const [copiedLink, setCopiedLink] = useState(false);
  const [joinCode, setJoinCode] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    TeamAPI.list().then((list) => {
      setTeams(list);
      if (list.length > 0) setSelectedTeamId(list[0].id);
    });
    RoomAPI.listPublic().then(setPublicRooms).catch(() => {});
  }, []);

  useEffect(() => {
    if (user?.fullName && !displayName) setDisplayName(user.fullName);
  }, [user, displayName]);

  const inviteUrl = createdRoom
    ? `${window.location.origin}/join/${createdRoom.roomCode}`
    : '';

  const shareText = createdRoom
    ? `Join my PKL Auction!\nRoom Code: ${createdRoom.roomCode}\nJoin here: ${inviteUrl}`
    : '';

  const handleCreate = async () => {
    setError('');
    if (!selectedTeamId) {
      setError('Please select your PKL team first.');
      return;
    }
    const cleanName = (displayName || user?.fullName || 'Host').trim();
    setBusy(true);
    try {
      const purseLakhs = seasonPreset.includes('Season 12') ? 500 : 350;
      const res = await RoomAPI.quickCreate({
        roomName: `${cleanName}'s PKL Auction`,
        gameMode: mode,
        privacy: mode === 'PUBLIC_MULTIPLAYER' ? 'PUBLIC' : 'PRIVATE',
        maxParticipants: mode === 'SINGLE_PLAYER' ? 1 : 12,
        numTeams: 12,
        initialPurse: purseLakhs,
        seasonPreset,
        hostTeamId: selectedTeamId,
        hostDisplayName: cleanName,
        minBidIncrement: 10,
        timerSeconds: 45,
        maxSquadSize: 18,
        playerPoolType: 'ALL',
        sharedTeamMode: false,
        autoProgress: false,
        chatEnabled: true,
      });

      if (res.token) {
        localStorage.setItem('pkl_token', res.token);
        window.dispatchEvent(new Event('storage'));
      }

      if (mode === 'PRIVATE_MULTIPLAYER') {
        setCreatedRoom(res.room);
      } else {
        // Reload briefly if guest token was just issued so AuthContext recognizes host
        if (res.token) window.location.href = `/rooms/${res.room.roomCode}`;
        else navigate(`/rooms/${res.room.roomCode}`);
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Could not create room.');
    } finally {
      setBusy(false);
    }
  };

  const handleNativeShare = async () => {
    if (navigator.share) {
      try {
        await navigator.share({ title: 'Join my PKL Auction!', text: shareText, url: inviteUrl });
        return;
      } catch {}
    }
    handleCopyLink();
  };

  const handleCopyLink = () => {
    navigator.clipboard?.writeText(inviteUrl);
    setCopiedLink(true);
    setTimeout(() => setCopiedLink(false), 2000);
  };

  const handleCopyCode = () => {
    navigator.clipboard?.writeText(createdRoom.roomCode);
    setCopiedCode(true);
    setTimeout(() => setCopiedCode(false), 2000);
  };

  const whatsappUrl = `https://wa.me/?text=${encodeURIComponent(shareText)}`;

  return (
    <div className="max-w-6xl mx-auto space-y-6">
      <div className="text-center space-y-2">
        <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-orange-500/15 border border-orange-500/40 text-orange-300 text-xs font-bold uppercase tracking-wider">
          <Wallet className="w-3.5 h-3.5" /> Official PKL Season 12 Baseline Purse: ₹5,00,00,000 (₹5 Cr) / Team
        </div>
        <h1 className="font-display text-4xl sm:text-5xl font-extrabold uppercase tracking-wide">
          Start Your PKL Auction
        </h1>
        <p className="text-sm text-slate-400">
          Pick a mode, select your franchise, create your room, and invite friends in seconds.
        </p>
      </div>

      {/* Mode Cards */}
      {!createdRoom && (
        <div className="grid md:grid-cols-3 gap-4">
          {[
            {
              key: 'PRIVATE_MULTIPLAYER',
              title: 'PRIVATE AUCTION',
              desc: 'Create a private room, pick your team, and share a link with friends.',
              icon: Lock,
              cls: 'border-orange-400/70 bg-orange-500/15 shadow-glowOrange',
            },
            {
              key: 'PUBLIC_MULTIPLAYER',
              title: 'PUBLIC AUCTION',
              desc: 'Join an open lobby or host a public PKL auction for anyone.',
              icon: Globe,
              cls: 'border-sky-400/70 bg-sky-500/15 shadow-glowBlue',
            },
            {
              key: 'SINGLE_PLAYER',
              title: 'SINGLE PLAYER',
              desc: 'Run a solo auction controlling all 12 teams independently.',
              icon: User,
              cls: 'border-emerald-400/70 bg-emerald-500/15',
            },
          ].map(({ key, title, desc, icon: Icon, cls }) => {
            const active = mode === key;
            return (
              <button
                key={key}
                type="button"
                onClick={() => { setMode(key); setError(''); }}
                className={`text-left p-5 rounded-2xl border transition ${
                  active ? cls : 'bg-navy-900/80 border-slate-700/70 hover:border-slate-500'
                }`}
              >
                <Icon className="w-7 h-7 text-white mb-2" />
                <div className="font-display text-2xl font-extrabold uppercase tracking-wide">{title}</div>
                <div className="text-xs text-slate-300 mt-1">{desc}</div>
              </button>
            );
          })}
        </div>
      )}

      {error && (
        <div className="p-3 rounded-xl bg-red-500/15 border border-red-500/40 text-red-300 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" /> {error}
        </div>
      )}

      {/* CREATED ROOM SHARE SCREEN */}
      {createdRoom ? (
        <div className="broadcast-card p-8 max-w-2xl mx-auto text-center space-y-6 border-orange-500/40">
          <div className="space-y-1">
            <div className="text-xs font-bold uppercase tracking-[0.2em] text-emerald-400">
              Private Room Ready • All 12 Teams Initialized at ₹5.00 Cr
            </div>
            <h2 className="font-display text-4xl font-extrabold uppercase">Share With Your Friends</h2>
          </div>

          <div className="p-5 rounded-2xl bg-navy-950 border-2 border-dashed border-orange-400/60 space-y-2">
            <div className="text-[11px] uppercase tracking-widest text-slate-400">Room Code</div>
            <div className="font-display text-6xl font-extrabold tracking-[0.25em] text-orange-300">
              {createdRoom.roomCode}
            </div>
            <div className="text-xs text-sky-300 break-all pt-1">{inviteUrl}</div>
          </div>

          <div className="grid sm:grid-cols-3 gap-3">
            <button onClick={handleNativeShare} className="btn-primary !py-3.5 text-sm">
              <Share2 className="w-4 h-4" /> Share Invitation
            </button>
            <a
              href={whatsappUrl}
              target="_blank"
              rel="noreferrer"
              className="inline-flex items-center justify-center gap-2 rounded-xl bg-emerald-600 hover:bg-emerald-500 px-4 py-3.5 text-sm font-bold text-white transition"
            >
              <MessageCircle className="w-4 h-4" /> WhatsApp Share
            </a>
            <button onClick={handleCopyCode} className="btn-ghost !py-3.5 text-sm">
              {copiedCode ? <Check className="w-4 h-4 text-emerald-400" /> : <Copy className="w-4 h-4" />}
              {copiedCode ? 'Code Copied!' : 'Copy Room Code'}
            </button>
          </div>

          {copiedLink && <div className="text-xs text-emerald-300">Invitation link copied to clipboard!</div>}

          <button
            onClick={() => {
              window.location.href = `/rooms/${createdRoom.roomCode}`;
            }}
            className="btn-blue w-full !py-3.5 text-base"
          >
            Enter Multiplayer Lobby <ArrowRight className="w-5 h-5" />
          </button>
        </div>
      ) : (
        /* SIMPLE 1-SCREEN TEAM SELECTION + CREATE ROOM */
        <div className="broadcast-card p-6 space-y-5">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="font-display text-2xl font-extrabold uppercase">
                Select Your PKL Team (All 12 Franchises)
              </h2>
              <p className="text-xs text-slate-400">
                Every team automatically starts with <b>{seasonPreset.includes('12') ? '₹5,00,00,000 (₹5 Cr)' : '₹3,50,00,000 (₹3.5 Cr)'}</b> • ₹0 spent • 0 players purchased
              </p>
            </div>
            <select
              className="input-dark !w-auto text-xs"
              value={seasonPreset}
              onChange={(e) => setSeasonPreset(e.target.value)}
            >
              <option value="Season 12 Baseline (₹5 Cr)">Season 12 Baseline — ₹5 Cr / team</option>
              <option value="Season 11 Retention Avg (₹3.5 Cr)">Season 11 Avg Post-Retention — ₹3.5 Cr</option>
            </select>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-3">
            {teams.map((t) => {
              const selected = selectedTeamId === t.id;
              return (
                <button
                  key={t.id}
                  type="button"
                  onClick={() => setSelectedTeamId(t.id)}
                  className={`p-3.5 rounded-2xl border text-left transition ${
                    selected
                      ? 'bg-sky-500/20 border-sky-400 shadow-glowBlue ring-2 ring-sky-400/30'
                      : 'bg-navy-950/80 border-slate-800 hover:border-orange-400/60'
                  }`}
                >
                  <div className="flex items-center gap-2.5">
                    <span
                      className="w-10 h-10 rounded-xl flex items-center justify-center font-display text-sm font-extrabold text-white shrink-0 shadow"
                      style={{ background: `linear-gradient(135deg, ${t.primaryColor}, ${t.accentColor}99)` }}
                    >
                      {t.shortCode}
                    </span>
                    <div className="min-w-0">
                      <div className="font-bold text-sm truncate text-white">{t.teamName}</div>
                      <div className="text-[10px] text-emerald-300 font-semibold">
                        {seasonPreset.includes('12') ? '₹5.00 Cr' : '₹3.50 Cr'}
                      </div>
                    </div>
                  </div>
                </button>
              );
            })}
          </div>

          <div className="flex flex-col sm:flex-row gap-3 pt-2 items-stretch sm:items-end">
            <div className="flex-1">
              <label className="block text-xs font-semibold text-slate-300 mb-1.5">
                Your Display Name (temporary game nickname)
              </label>
              <input
                className="input-dark"
                placeholder="e.g. Aswin"
                maxLength={40}
                value={displayName}
                onChange={(e) => setDisplayName(e.target.value)}
              />
            </div>
            <button
              disabled={busy || !selectedTeamId}
              onClick={handleCreate}
              className="btn-primary !px-8 !py-3 text-base shrink-0"
            >
              <Sparkles className="w-5 h-5" />
              {busy
                ? 'Creating...'
                : mode === 'PRIVATE_MULTIPLAYER'
                ? 'CREATE ROOM'
                : mode === 'PUBLIC_MULTIPLAYER'
                ? 'CREATE PUBLIC ROOM'
                : 'START SOLO AUCTION'}
            </button>
          </div>
        </div>
      )}

      {/* Quick Join by Code + Public Rooms */}
      {!createdRoom && (
        <div className="grid lg:grid-cols-12 gap-4">
          <div className="lg:col-span-5 broadcast-card p-5 space-y-3">
            <h3 className="font-bold text-base">Have a Room Code? Join Instantly</h3>
            <div className="flex gap-2">
              <input
                className="input-dark font-display text-xl uppercase tracking-[0.2em]"
                maxLength={8}
                placeholder="PKL7X9"
                value={joinCode}
                onChange={(e) => setJoinCode(e.target.value.toUpperCase())}
              />
              <button
                type="button"
                disabled={!joinCode.trim()}
                onClick={() => navigate(`/join/${joinCode.trim().toUpperCase()}`)}
                className="btn-blue shrink-0"
              >
                Join <ArrowRight className="w-4 h-4" />
              </button>
            </div>
          </div>

          <div className="lg:col-span-7 broadcast-card p-5 space-y-3">
            <h3 className="font-bold text-base">Open Public Rooms</h3>
            {publicRooms.length === 0 ? (
              <div className="text-xs text-slate-500">No open public rooms right now — create one above!</div>
            ) : (
              <div className="space-y-2 max-h-36 overflow-y-auto">
                {publicRooms.map((r) => (
                  <Link
                    key={r.roomCode}
                    to={`/join/${r.roomCode}`}
                    className="p-2.5 rounded-xl bg-navy-950 border border-slate-800 hover:border-sky-400/50 flex items-center justify-between text-xs"
                  >
                    <span>
                      <b className="text-white">{r.roomName}</b> • Code <b className="text-orange-300">{r.roomCode}</b> •{' '}
                      {r.participantCount}/{r.maxParticipants} • {formatInrLakhs(r.initialPurse)}
                    </span>
                    <span className="text-sky-400 font-bold">Join →</span>
                  </Link>
                ))}
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}

