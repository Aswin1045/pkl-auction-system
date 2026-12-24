import React, { useEffect, useState } from 'react';
import { Flame, Save, Plus, AlertCircle, CheckCircle2 } from 'lucide-react';
import { AuctionAPI, RatingAPI } from '../api/client';
import { useAuth } from '../context/AuthContext';

export default function AuctionConfigPage() {
  const { isAdmin } = useAuth();
  const [weights, setWeights] = useState(null);
  const [auctions, setAuctions] = useState([]);
  const [newAuction, setNewAuction] = useState({
    title: 'PKL Custom Auction Session',
    season: 'Season 12 Demo',
    bidIncrement: 5,
    timerSeconds: 45,
    aiDraftModeEnabled: false,
  });
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  useEffect(() => {
    RatingAPI.getConfig().then(setWeights);
    AuctionAPI.list().then(setAuctions);
  }, []);

  if (!isAdmin) {
    return (
      <div className="broadcast-card p-10 text-center space-y-2">
        <AlertCircle className="w-10 h-10 text-amber-400 mx-auto" />
        <div className="font-bold text-lg">Admin Access Required</div>
        <div className="text-sm text-slate-400">Sign in as Admin to edit rating weights and create auctions.</div>
      </div>
    );
  }

  const saveWeights = async (e) => {
    e.preventDefault();
    setErr('');
    setMsg('');
    try {
      const updated = await RatingAPI.updateConfig(weights);
      setWeights(updated);
      setMsg('Rating weights saved and all players recalculated!');
    } catch (e2) {
      setErr(e2.response?.data?.message || 'Each position weight group must sum to 100%.');
    }
  };

  const createAuction = async (e) => {
    e.preventDefault();
    setErr('');
    setMsg('');
    try {
      const created = await AuctionAPI.create({
        ...newAuction,
        bidIncrement: Number(newAuction.bidIncrement),
        timerSeconds: Number(newAuction.timerSeconds),
      });
      await AuctionAPI.start(created.id);
      setMsg(`Created & started "${created.title}".`);
      AuctionAPI.list().then(setAuctions);
    } catch (e2) {
      setErr(e2.response?.data?.message || 'Failed to create auction.');
    }
  };

  const toggleDraftMode = async (a) => {
    await AuctionAPI.updateConfig(a.id, { aiDraftModeEnabled: !a.aiDraftModeEnabled });
    setMsg(`Toggled AI Draft Mode for "${a.title}".`);
    AuctionAPI.list().then(setAuctions);
  };

  const weightField = (label, key) => (
    <div key={key}>
      <label className="block text-[11px] text-slate-400 mb-1">{label} (%)</label>
      <input
        type="number"
        step="1"
        className="input-dark text-xs"
        value={weights?.[key] ?? 0}
        onChange={(e) => setWeights({ ...weights, [key]: Number(e.target.value) })}
      />
    </div>
  );

  return (
    <div className="space-y-6">
      <div>
        <h1 className="font-display text-3xl sm:text-4xl font-extrabold uppercase tracking-wide flex items-center gap-2">
          <Flame className="w-8 h-8 text-orange-400" /> Auction & Rating Configuration
        </h1>
        <p className="text-sm text-slate-400">
          Customize position-specific rating weights, create new auctions, and toggle optional AI Draft Mode
        </p>
      </div>

      {msg && (
        <div className="p-3 rounded-xl bg-emerald-500/15 border border-emerald-500/35 text-emerald-300 text-xs flex items-center gap-2">
          <CheckCircle2 className="w-4 h-4" /> {msg}
        </div>
      )}
      {err && (
        <div className="p-3 rounded-xl bg-red-500/15 border border-red-500/35 text-red-300 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4" /> {err}
        </div>
      )}

      {/* Rating Weights */}
      {weights && (
        <form onSubmit={saveWeights} className="broadcast-card p-5 space-y-5">
          <h2 className="font-bold text-base">Configurable Rating Weights (Each group must sum to 100%)</h2>
          <div className="grid lg:grid-cols-3 gap-5">
            <div className="p-4 rounded-xl bg-navy-950/75 border border-orange-500/30 space-y-2.5">
              <div className="font-bold text-sm text-orange-300">Raider Weights</div>
              {weightField('Raid Success Rate', 'raiderRaidSrWeight')}
              {weightField('Avg Raid Points', 'raiderAvgRaidWeight')}
              {weightField('Total Raid Points', 'raiderTotalRaidWeight')}
              {weightField('Consistency', 'raiderConsistencyWeight')}
              {weightField('Match Participation', 'raiderMatchesWeight')}
            </div>

            <div className="p-4 rounded-xl bg-navy-950/75 border border-sky-500/30 space-y-2.5">
              <div className="font-bold text-sm text-sky-300">Defender Weights</div>
              {weightField('Tackle Success Rate', 'defenderTackleSrWeight')}
              {weightField('Avg Tackle Points', 'defenderAvgTackleWeight')}
              {weightField('Total Tackle Points', 'defenderTotalTackleWeight')}
              {weightField('Consistency', 'defenderConsistencyWeight')}
              {weightField('Match Participation', 'defenderMatchesWeight')}
            </div>

            <div className="p-4 rounded-xl bg-navy-950/75 border border-emerald-500/30 space-y-2.5">
              <div className="font-bold text-sm text-emerald-300">All-Rounder Weights</div>
              {weightField('Raiding Rating', 'allrounderRaidWeight')}
              {weightField('Defense Rating', 'allrounderDefenseWeight')}
              {weightField('Consistency', 'allrounderConsistencyWeight')}
              {weightField('Match Participation', 'allrounderMatchesWeight')}
            </div>
          </div>
          <button type="submit" className="btn-blue text-xs">
            <Save className="w-4 h-4" /> Save Weights & Recalculate All Players
          </button>
        </form>
      )}

      {/* Create New Auction */}
      <form onSubmit={createAuction} className="broadcast-card p-5 space-y-4">
        <h2 className="font-bold text-base flex items-center gap-2">
          <Plus className="w-4 h-4 text-orange-400" /> Launch New PKL Auction
        </h2>
        <div className="grid sm:grid-cols-2 lg:grid-cols-4 gap-3">
          <input required className="input-dark lg:col-span-2" placeholder="Auction Title" value={newAuction.title} onChange={(e) => setNewAuction({ ...newAuction, title: e.target.value })} />
          <input required type="number" className="input-dark" placeholder="Increment (₹L)" value={newAuction.bidIncrement} onChange={(e) => setNewAuction({ ...newAuction, bidIncrement: e.target.value })} />
          <input required type="number" className="input-dark" placeholder="Timer (sec)" value={newAuction.timerSeconds} onChange={(e) => setNewAuction({ ...newAuction, timerSeconds: e.target.value })} />
        </div>
        <label className="flex items-center gap-2 text-xs text-slate-300 cursor-pointer">
          <input
            type="checkbox"
            checked={newAuction.aiDraftModeEnabled}
            onChange={(e) => setNewAuction({ ...newAuction, aiDraftModeEnabled: e.target.checked })}
          />
          Enable optional AI Draft Mode (allows auto-assigning to highest-suitability team, flagged as <code>AI_DRAFT</code>)
        </label>
        <button type="submit" className="btn-primary text-xs">
          Create & Start Auction
        </button>
      </form>

      {/* Active Auctions */}
      <div className="broadcast-card p-5 space-y-3">
        <h2 className="font-bold text-base">Manage Existing Auctions</h2>
        <div className="space-y-2">
          {auctions.map((a) => (
            <div key={a.id} className="p-3 rounded-xl bg-navy-950/75 border border-slate-800 flex flex-wrap items-center justify-between gap-3 text-xs">
              <div>
                <div className="font-bold text-white">{a.title}</div>
                <div className="text-slate-400">
                  Status: {a.status} • Increment: ₹{a.bidIncrement}L • Timer: {a.timerSeconds}s • AI Draft:{' '}
                  <b className={a.aiDraftModeEnabled ? 'text-violet-300' : 'text-slate-400'}>
                    {a.aiDraftModeEnabled ? 'ENABLED' : 'DISABLED'}
                  </b>
                </div>
              </div>
              <button onClick={() => toggleDraftMode(a)} className="btn-ghost !py-1.5 text-xs">
                Toggle AI Draft Mode
              </button>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}

