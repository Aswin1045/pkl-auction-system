import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  Users,
  Lock,
  Globe,
  User,
  Plus,
  LogIn,
  Search,
  AlertCircle,
  ArrowRight,
  Crown,
} from 'lucide-react';
import { RoomAPI } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { formatInrLakhs } from '../utils/format';

export default function MultiplayerHubPage() {
  const { user } = useAuth();
  const navigate = useNavigate();

  const [publicRooms, setPublicRooms] = useState([]);
  const [myRooms, setMyRooms] = useState([]);
  const [joinCode, setJoinCode] = useState('');
  const [preview, setPreview] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const [form, setForm] = useState({
    roomName: '',
    gameMode: 'PRIVATE_MULTIPLAYER',
    privacy: 'PRIVATE',
    maxParticipants: 6,
    numTeams: 6,
    initialPurse: 500,
    auctionType: 'STANDARD',
    minBidIncrement: 5,
    timerSeconds: 45,
    maxSquadSize: 15,
    playerPoolType: 'ALL',
    sharedTeamMode: false,
    autoProgress: false,
    chatEnabled: true,
  });

  const refresh = () => {
    RoomAPI.listPublic().then(setPublicRooms).catch(() => {});
    if (user) {
      RoomAPI.listMine().then(setMyRooms).catch(() => {});
    }
  };

  useEffect(() => {
    refresh();
  }, [user]);

  const handlePreview = async (e) => {
    e.preventDefault();
    setError('');
    setPreview(null);
    const cleaned = joinCode.trim().toUpperCase();
    if (cleaned.length < 4) {
      setError('Enter a valid 6-character room code (e.g. PKL7X9).');
      return;
    }
    try {
      const p = await RoomAPI.preview(cleaned);
      setPreview(p);
    } catch (err) {
      setError(err.response?.data?.message || 'Room code not found.');
    }
  };

  const handleJoin = async (code) => {
    if (!user) {
      navigate('/auth');
      return;
    }
    setError('');
    setBusy(true);
    try {
      await RoomAPI.join(code);
      navigate(`/rooms/${code.toUpperCase()}`);
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to join room.');
    } finally {
      setBusy(false);
    }
  };

  const handleCreate = async (e) => {
    e.preventDefault();
    if (!user) {
      navigate('/auth');
      return;
    }
    setError('');
    setBusy(true);
    try {
      const room = await RoomAPI.create({
        ...form,
        maxParticipants: Number(form.maxParticipants),
        numTeams: Number(form.numTeams),
        initialPurse: Number(form.initialPurse),
        minBidIncrement: Number(form.minBidIncrement),
        timerSeconds: Number(form.timerSeconds),
        maxSquadSize: Number(form.maxSquadSize),
        privacy: form.gameMode === 'PUBLIC_MULTIPLAYER' ? 'PUBLIC' : 'PRIVATE',
      });
      navigate(`/rooms/${room.roomCode}`);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to create room.');
    } finally {
      setBusy(false);
    }
  };

  const modeCards = [
    {
      mode: 'SINGLE_PLAYER',
      title: 'Single Player Auction',
      desc: 'Control all teams yourself in a private sandbox room.',
      icon: User,
      accent: 'border-emerald-500/40 bg-emerald-500/10',
    },
    {
      mode: 'PRIVATE_MULTIPLAYER',
      title: 'Private Friends Room',
      desc: 'Generate a 6-char room code & invite link for friends only.',
      icon: Lock,
      accent: 'border-orange-500/45 bg-orange-500/10',
    },
    {
      mode: 'PUBLIC_MULTIPLAYER',
      title: 'Public Multiplayer Room',
      desc: 'Listed openly so anyone can join while lobby slots last.',
      icon: Globe,
      accent: 'border-sky-500/45 bg-sky-500/10',
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="font-display text-3xl sm:text-4xl font-extrabold uppercase tracking-wide flex items-center gap-2">
            <Users className="w-8 h-8 text-orange-400" /> Multiplayer Friends Arena
          </h1>
          <p className="text-sm text-slate-400">
            Create private invite-only rooms, join friends by 6-character code, or compete in public PKL lobbies
          </p>
        </div>
        {!user && (
          <Link to="/auth" className="btn-primary text-xs">
            <LogIn className="w-4 h-4" /> Sign In to Play
          </Link>
        )}
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-red-500/15 border border-red-500/40 text-red-300 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" /> {error}
        </div>
      )}

      {/* 3 Game Mode Cards */}
      <div className="grid md:grid-cols-3 gap-4">
        {modeCards.map(({ mode, title, desc, icon: Icon, accent }) => {
          const active = form.gameMode === mode;
          return (
            <button
              key={mode}
              type="button"
              onClick={() =>
                setForm({
                  ...form,
                  gameMode: mode,
                  privacy: mode === 'PUBLIC_MULTIPLAYER' ? 'PUBLIC' : 'PRIVATE',
                  maxParticipants: mode === 'SINGLE_PLAYER' ? 1 : Math.max(2, form.maxParticipants),
                })
              }
              className={`text-left p-5 rounded-2xl border transition ${
                active
                  ? `${accent} ring-2 ring-white/20`
                  : 'bg-navy-900/80 border-slate-700/70 hover:border-slate-500'
              }`}
            >
              <Icon className="w-6 h-6 text-white mb-2" />
              <div className="font-bold text-base text-white">{title}</div>
              <div className="text-xs text-slate-300 mt-1">{desc}</div>
            </button>
          );
        })}
      </div>

      <div className="grid xl:grid-cols-12 gap-5">
        {/* Create Room Form */}
        <form onSubmit={handleCreate} className="xl:col-span-7 broadcast-card p-5 space-y-4">
          <h2 className="font-bold text-lg flex items-center gap-2">
            <Plus className="w-5 h-5 text-orange-400" /> Create Auction Room ({form.gameMode.replace(/_/g, ' ')})
          </h2>

          <div className="grid sm:grid-cols-2 gap-3">
            <div className="sm:col-span-2">
              <label className="block text-[11px] font-semibold text-slate-400 mb-1">Room Name</label>
              <input
                required
                minLength={3}
                className="input-dark"
                placeholder="e.g. Weekend PKL Clash"
                value={form.roomName}
                onChange={(e) => setForm({ ...form, roomName: e.target.value })}
              />
            </div>

            {form.gameMode !== 'SINGLE_PLAYER' && (
              <div>
                <label className="block text-[11px] font-semibold text-slate-400 mb-1">Max Participants</label>
                <input
                  type="number"
                  min={2}
                  max={12}
                  className="input-dark"
                  value={form.maxParticipants}
                  onChange={(e) => setForm({ ...form, maxParticipants: e.target.value })}
                />
              </div>
            )}

            <div>
              <label className="block text-[11px] font-semibold text-slate-400 mb-1">Participating Teams (2–12)</label>
              <input
                type="number"
                min={2}
                max={12}
                className="input-dark"
                value={form.numTeams}
                onChange={(e) => setForm({ ...form, numTeams: e.target.value })}
              />
            </div>

            <div>
              <label className="block text-[11px] font-semibold text-slate-400 mb-1">Initial Purse (₹ Lakhs)</label>
              <input
                type="number"
                min={50}
                step={10}
                className="input-dark"
                value={form.initialPurse}
                onChange={(e) => setForm({ ...form, initialPurse: e.target.value })}
              />
            </div>

            <div>
              <label className="block text-[11px] font-semibold text-slate-400 mb-1">Min Bid Increment (₹L)</label>
              <input
                type="number"
                min={1}
                className="input-dark"
                value={form.minBidIncrement}
                onChange={(e) => setForm({ ...form, minBidIncrement: e.target.value })}
              />
            </div>

            <div>
              <label className="block text-[11px] font-semibold text-slate-400 mb-1">Auction Timer (sec)</label>
              <input
                type="number"
                min={10}
                max={180}
                className="input-dark"
                value={form.timerSeconds}
                onChange={(e) => setForm({ ...form, timerSeconds: e.target.value })}
              />
            </div>

            <div>
              <label className="block text-[11px] font-semibold text-slate-400 mb-1">Max Squad Size</label>
              <input
                type="number"
                min={3}
                max={25}
                className="input-dark"
                value={form.maxSquadSize}
                onChange={(e) => setForm({ ...form, maxSquadSize: e.target.value })}
              />
            </div>

            <div>
              <label className="block text-[11px] font-semibold text-slate-400 mb-1">Player Pool</label>
              <select
                className="input-dark"
                value={form.playerPoolType}
                onChange={(e) => setForm({ ...form, playerPoolType: e.target.value })}
              >
                <option value="ALL">All PKL Players (24)</option>
                <option value="ELITE">Elite Only (80+ Rating)</option>
                <option value="RAIDERS">Raiders Only</option>
                <option value="DEFENDERS">Defenders Only</option>
                <option value="ALL_ROUNDERS">All-Rounders Only</option>
              </select>
            </div>

            <div>
              <label className="block text-[11px] font-semibold text-slate-400 mb-1">Auction Type</label>
              <select
                className="input-dark"
                value={form.auctionType}
                onChange={(e) => setForm({ ...form, auctionType: e.target.value })}
              >
                <option value="STANDARD">Standard Live Auction</option>
                <option value="BLITZ">Blitz Fast Auction</option>
                <option value="MEGA">Mega Squad Draft</option>
              </select>
            </div>
          </div>

          <div className="flex flex-wrap gap-5 pt-1 text-xs text-slate-300">
            <label className="flex items-center gap-2 cursor-pointer">
              <input
                type="checkbox"
                checked={form.sharedTeamMode}
                onChange={(e) => setForm({ ...form, sharedTeamMode: e.target.checked })}
              />
              Allow Shared Team Control
            </label>
            <label className="flex items-center gap-2 cursor-pointer">
              <input
                type="checkbox"
                checked={form.autoProgress}
                onChange={(e) => setForm({ ...form, autoProgress: e.target.checked })}
              />
              Auto-advance to next player after Sold/Unsold
            </label>
            <label className="flex items-center gap-2 cursor-pointer">
              <input
                type="checkbox"
                checked={form.chatEnabled}
                onChange={(e) => setForm({ ...form, chatEnabled: e.target.checked })}
              />
              Enable Room Chat
            </label>
          </div>

          <button type="submit" disabled={busy} className="btn-primary">
            <Plus className="w-4 h-4" /> {busy ? 'Creating Room...' : 'Create Room & Enter Lobby'}
          </button>
        </form>

        {/* Join by Code + Preview */}
        <div className="xl:col-span-5 space-y-5">
          <div className="broadcast-card p-5 space-y-4">
            <h2 className="font-bold text-lg flex items-center gap-2">
              <Search className="w-5 h-5 text-sky-400" /> Join with Room Code
            </h2>
            <form onSubmit={handlePreview} className="flex gap-2">
              <input
                className="input-dark font-display text-xl uppercase tracking-[0.22em]"
                maxLength={8}
                placeholder="PKL7X9"
                value={joinCode}
                onChange={(e) => setJoinCode(e.target.value.toUpperCase())}
              />
              <button type="submit" className="btn-blue shrink-0">
                Preview
              </button>
            </form>

            {preview && (
              <div className="p-4 rounded-xl bg-navy-950/90 border border-sky-500/40 space-y-3">
                <div className="flex items-center justify-between">
                  <div>
                    <div className="font-bold text-white text-base">{preview.roomName}</div>
                    <div className="text-xs text-slate-400 flex items-center gap-1 mt-0.5">
                      <Crown className="w-3.5 h-3.5 text-amber-400" /> Host: {preview.hostName}
                    </div>
                  </div>
                  <span className="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-sky-500/20 text-sky-300 border border-sky-500/40">
                    {preview.status}
                  </span>
                </div>
                <div className="grid grid-cols-3 gap-2 text-center text-xs">
                  <div className="p-2 rounded-lg bg-navy-900">
                    <div className="text-[10px] text-slate-500">Players</div>
                    <div className="font-bold text-white">
                      {preview.participantCount}/{preview.maxParticipants}
                    </div>
                  </div>
                  <div className="p-2 rounded-lg bg-navy-900">
                    <div className="text-[10px] text-slate-500">Open Slots</div>
                    <div className="font-bold text-emerald-300">{preview.availableSlots}</div>
                  </div>
                  <div className="p-2 rounded-lg bg-navy-900">
                    <div className="text-[10px] text-slate-500">Purse</div>
                    <div className="font-bold text-orange-300">{formatInrLakhs(preview.initialPurse)}</div>
                  </div>
                </div>
                {preview.selectedTeamNames?.length > 0 && (
                  <div className="text-[11px] text-slate-400">
                    Claimed teams: <b className="text-slate-200">{preview.selectedTeamNames.join(', ')}</b>
                  </div>
                )}
                <button
                  disabled={busy || (preview.status !== 'LOBBY' && !myRooms.some((r) => r.roomCode === preview.roomCode))}
                  onClick={() => handleJoin(preview.roomCode)}
                  className="btn-primary w-full text-xs"
                >
                  {preview.status === 'LOBBY' ? 'Join Room Lobby' : 'Room Already Started'}
                  <ArrowRight className="w-4 h-4" />
                </button>
              </div>
            )}
          </div>

          {/* My Active Rooms */}
          {user && myRooms.length > 0 && (
            <div className="broadcast-card p-5 space-y-3">
              <h2 className="font-bold text-base">My Rooms (Quick Rejoin)</h2>
              <div className="space-y-2 max-h-60 overflow-y-auto pr-1">
                {myRooms.map((r) => (
                  <Link
                    key={r.roomCode}
                    to={`/rooms/${r.roomCode}`}
                    className="p-3 rounded-xl bg-navy-950/75 border border-slate-800 hover:border-orange-400/50 transition flex items-center justify-between"
                  >
                    <div>
                      <div className="font-bold text-sm text-white">{r.roomName}</div>
                      <div className="text-[11px] text-slate-400">
                        Code: <b className="text-orange-300 tracking-wider">{r.roomCode}</b> • {r.status}
                      </div>
                    </div>
                    <span className="text-xs font-bold text-sky-400 flex items-center gap-1">
                      Enter <ArrowRight className="w-3.5 h-3.5" />
                    </span>
                  </Link>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>

      {/* Public Rooms Browser */}
      <div className="broadcast-card p-5 space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="font-bold text-lg flex items-center gap-2">
            <Globe className="w-5 h-5 text-sky-400" /> Public Multiplayer Rooms
          </h2>
          <button onClick={refresh} className="btn-ghost !py-1.5 text-xs">
            Refresh
          </button>
        </div>
        {publicRooms.length === 0 ? (
          <div className="text-sm text-slate-500 py-6 text-center">
            No public rooms open right now. Create one above to invite players!
          </div>
        ) : (
          <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-3">
            {publicRooms.map((r) => (
              <div key={r.roomCode} className="p-4 rounded-xl bg-navy-950/80 border border-slate-800 space-y-2.5">
                <div className="flex items-center justify-between">
                  <div className="font-bold text-white truncate">{r.roomName}</div>
                  <span className="text-[10px] font-bold px-2 py-0.5 rounded bg-sky-500/20 text-sky-300">
                    {r.status}
                  </span>
                </div>
                <div className="text-xs text-slate-400">
                  Host: {r.hostName} • Code: <b className="text-orange-300">{r.roomCode}</b>
                </div>
                <div className="flex items-center justify-between text-xs pt-1">
                  <span className="text-slate-300">
                    {r.participantCount}/{r.maxParticipants} joined ({r.availableSlots} open)
                  </span>
                  <button
                    disabled={busy || r.status !== 'LOBBY' || r.availableSlots === 0}
                    onClick={() => handleJoin(r.roomCode)}
                    className="btn-blue !py-1 !px-3 text-xs"
                  >
                    Join
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}

