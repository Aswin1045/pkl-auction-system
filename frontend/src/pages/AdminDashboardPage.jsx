import React, { useEffect, useState } from 'react';
import { Settings, Plus, RefreshCw, AlertCircle, CheckCircle2, Upload, Image as ImageIcon, Download, FileCheck2 } from 'lucide-react';
import { ImportAPI, MlAPI, PlayerAPI, RatingAPI } from '../api/client';
import { useAuth } from '../context/AuthContext';
import PlayerAvatar from '../components/PlayerAvatar';
import { formatInrLakhs } from '../utils/format';

export default function AdminDashboardPage() {
  const { isAdmin } = useAuth();
  const [players, setPlayers] = useState([]);
  const [qualityReport, setQualityReport] = useState(null);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [csvFile, setCsvFile] = useState(null);
  const [imageJsonFile, setImageJsonFile] = useState(null);
  const [imageImportSummary, setImageImportSummary] = useState(null);
  const [importingImages, setImportingImages] = useState(false);
  const [importSeason, setImportSeason] = useState('Season 11');
  const [importCategory, setImportCategory] = useState('ACTIVE_SQUAD');
  const [importSummary, setImportSummary] = useState(null);
  const [importing, setImporting] = useState(false);
  const [form, setForm] = useState({
    playerName: '',
    age: 24,
    nationality: 'India',
    position: 'RAIDER',
    category: 'B',
    previousTeam: 'Free Agent',
    basePrice: 20,
    profileImageUrl: '',
    imageSourceNote: '',
    strengths: '',
    weaknesses: '',
  });

  const loadPlayers = () => PlayerAPI.list({ sortBy: 'name', sortDir: 'asc' }).then(setPlayers);
  const loadQualityReport = () => {
    if (!isAdmin) return;
    ImportAPI.dataQualityReport().then(setQualityReport).catch(() => {});
  };

  useEffect(() => {
    loadPlayers();
    loadQualityReport();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [isAdmin]);

  if (!isAdmin) {
    return (
      <div className="broadcast-card p-10 text-center space-y-2">
        <AlertCircle className="w-10 h-10 text-amber-400 mx-auto" />
        <div className="font-bold text-lg">Admin Access Required</div>
        <div className="text-sm text-slate-400">
          Please sign in with an Administrator account (<code>admin@pklauction.ai</code> / <code>Admin@123</code>) to manage players, photos, ratings, and ML refreshes.
        </div>
      </div>
    );
  }

  const handleCreatePlayer = async (e) => {
    e.preventDefault();
    setErr('');
    setMsg('');
    try {
      await PlayerAPI.create({
        ...form,
        age: Number(form.age),
        basePrice: Number(form.basePrice),
        dataSource: 'DEMONSTRATION_DATA',
      });
      setMsg(`Added ${form.playerName} and recalculated rating + prediction.`);
      setForm({ ...form, playerName: '', profileImageUrl: '', imageSourceNote: '', strengths: '', weaknesses: '' });
      loadPlayers();
      loadQualityReport();
    } catch (e2) {
      setErr(e2.response?.data?.message || 'Failed to add player.');
    }
  };

  const handleRecalc = async () => {
    setErr('');
    const r = await RatingAPI.recalculate();
    setMsg(`Recalculated ratings for ${r.recalculatedPlayers} players.`);
    loadPlayers();
  };

  const handleRefreshMl = async () => {
    setErr('');
    const r = await MlAPI.refreshAll();
    setMsg(`Refreshed ML predictions for ${r.refreshedPlayers} players.`);
    loadPlayers();
  };

  const handleBulkPlayerImport = async (e) => {
    e.preventDefault();
    if (!csvFile) return;
    setErr('');
    setMsg('');
    setImporting(true);
    try {
      let summary;
      if (csvFile.name.toLowerCase().endsWith('.json')) {
        const text = await csvFile.text();
        const records = JSON.parse(text);
        if (!Array.isArray(records)) {
          throw new Error('JSON file must contain an array of player objects.');
        }
        summary = await ImportAPI.uploadJson(records, importSeason, importCategory);
      } else {
        summary = await ImportAPI.uploadCsv(csvFile, importSeason, importCategory);
      }
      setImportSummary(summary);
      setMsg(`Import complete: ${summary.importedPlayers} new, ${summary.updatedPlayers} updated, ${summary.duplicateSkipped} duplicates skipped.`);
      loadPlayers();
      loadQualityReport();
    } catch (e2) {
      setErr(e2.response?.data?.message || e2.message || 'Player import failed.');
    } finally {
      setImporting(false);
    }
  };

  const handleImageJsonImport = async (e) => {
    e.preventDefault();
    if (!imageJsonFile) return;
    setErr('');
    setMsg('');
    setImportingImages(true);
    try {
      const text = await imageJsonFile.text();
      const raw = JSON.parse(text);
      if (!Array.isArray(raw)) {
        throw new Error('JSON file must contain an array of image mapping objects.');
      }
      const normalized = raw.map((r) => ({
        playerName: r.playerName || r.player_name || '',
        team: r.team || '',
        imageUrl: r.imageUrl || r.image_url || '',
        sourceNote: r.sourceNote || r.source_note || '',
        profileSourceUrl: r.profileSourceUrl || r.profile_source_url || '',
      }));
      const res = await ImportAPI.importImages(normalized);
      setImageImportSummary(res);
      setMsg(`Image mapping complete: ${res.matched} matched, ${res.unmatched} unmatched, ${res.invalidUrls} invalid URLs.`);
      loadPlayers();
      loadQualityReport();
    } catch (e2) {
      setErr(e2.response?.data?.message || e2.message || 'Image mapping import failed.');
    } finally {
      setImportingImages(false);
    }
  };

  const downloadCsvFromRows = (filename, headers, rows) => {
    const escape = (v) => `"${String(v ?? '').replace(/"/g, '""')}"`;
    const body = [headers.join(','), ...rows.map((r) => headers.map((h) => escape(r[h])).join(','))].join('\n');
    const blob = new Blob([body], { type: 'text/csv' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = filename;
    a.click();
  };

  const downloadSampleCsv = () => {
    const sample = 'player_name,position,team,season,roster_category,nationality,age,base_price,sold_price,matches_played,total_raid_points,total_tackle_points,profile_image_url,profile_source_url\n"Sample Raider",RAIDER,"Tamil Thalaivas","Season 11",ACTIVE_SQUAD,India,24,20,,50,280,15,,https://www.prokabaddi.com\n';
    const blob = new Blob([sample], { type: 'text/csv' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = 'pkl_players_import_template.csv';
    a.click();
  };

  const handlePhotoUpdate = async (p) => {
    const nextUrl = window.prompt(`Enter verified free-license image URL for ${p.playerName} (leave blank for avatar):`, p.profileImageUrl || '');
    if (nextUrl === null) return;
    await PlayerAPI.update(p.id, {
      playerName: p.playerName,
      profileImageUrl: nextUrl.trim() || null,
      imageSourceNote: nextUrl.trim() ? 'Admin updated URL' : 'Fallback avatar',
      age: p.age,
      nationality: p.nationality,
      position: p.position,
      category: p.category,
      previousTeam: p.previousTeam,
      basePrice: p.basePrice,
      strengths: p.strengths,
      weaknesses: p.weaknesses,
      dataSource: p.dataSource,
    });
    setMsg(`Updated photo URL for ${p.playerName}.`);
    loadPlayers();
    loadQualityReport();
  };

  const photoPct = qualityReport?.totalUniquePlayers
    ? Math.round((qualityReport.withPhotoCount / qualityReport.totalUniquePlayers) * 100)
    : 0;
  const statsPct = qualityReport?.totalUniquePlayers
    ? Math.round((qualityReport.withStatsCount / qualityReport.totalUniquePlayers) * 100)
    : 0;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="font-display text-3xl sm:text-4xl font-extrabold uppercase tracking-wide flex items-center gap-2">
            <Settings className="w-8 h-8 text-orange-400" /> Admin Dashboard
          </h1>
          <p className="text-sm text-slate-400">
            Manage players, verified photo URLs, data quality reports, rating recalculations, and ML sync
          </p>
        </div>
        <div className="flex gap-2">
          <button onClick={handleRecalc} className="btn-blue text-xs">
            <RefreshCw className="w-4 h-4" /> Recalculate Ratings
          </button>
          <button onClick={handleRefreshMl} className="btn-ghost text-xs">
            <RefreshCw className="w-4 h-4" /> Refresh ML Predictions
          </button>
        </div>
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

      {/* Data Quality & Missing Photos/Stats Report */}
      {qualityReport && (
        <div className="broadcast-card p-5 space-y-4 border-emerald-500/25">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="font-bold text-base flex items-center gap-2">
              <FileCheck2 className="w-4 h-4 text-emerald-400" /> Data Quality & Missing Photos/Stats Report
            </h2>
            <button type="button" onClick={loadQualityReport} className="btn-ghost !py-1 text-xs">
              <RefreshCw className="w-3.5 h-3.5" /> Refresh Report
            </button>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-2.5 text-center text-xs">
            <div className="p-3 rounded-xl bg-navy-950/80 border border-slate-800">
              <div className="text-[10px] uppercase text-slate-500">Unique Players</div>
              <div className="font-display text-2xl font-extrabold text-white">{qualityReport.totalUniquePlayers}</div>
            </div>
            <div className="p-3 rounded-xl bg-emerald-500/10 border border-emerald-500/30">
              <div className="text-[10px] uppercase text-emerald-300">Indian</div>
              <div className="font-display text-2xl font-extrabold text-emerald-300">{qualityReport.indianPlayersCount}</div>
            </div>
            <div className="p-3 rounded-xl bg-violet-500/10 border border-violet-500/30">
              <div className="text-[10px] uppercase text-violet-300">Foreign</div>
              <div className="font-display text-2xl font-extrabold text-violet-300">{qualityReport.foreignPlayersCount}</div>
            </div>
            <div className="p-3 rounded-xl bg-sky-500/10 border border-sky-500/30">
              <div className="text-[10px] uppercase text-sky-300">Verified Photos</div>
              <div className="font-display text-2xl font-extrabold text-sky-300">
                {qualityReport.withPhotoCount}
                <span className="text-xs font-sans text-slate-400"> / {qualityReport.totalUniquePlayers}</span>
              </div>
            </div>
            <div className="p-3 rounded-xl bg-amber-500/10 border border-amber-500/30">
              <div className="text-[10px] uppercase text-amber-300">Missing Photos</div>
              <div className="font-display text-2xl font-extrabold text-amber-300">{qualityReport.missingPhotoCount}</div>
            </div>
            <div className="p-3 rounded-xl bg-orange-500/10 border border-orange-500/30">
              <div className="text-[10px] uppercase text-orange-300">Missing Stats</div>
              <div className="font-display text-2xl font-extrabold text-orange-300">{qualityReport.missingStatsCount}</div>
            </div>
          </div>

          <div className="grid sm:grid-cols-2 gap-4 text-xs">
            <div className="space-y-1.5">
              <div className="flex justify-between">
                <span className="text-slate-300 font-semibold">Verified Portrait Coverage</span>
                <span className="text-sky-300 font-bold">{photoPct}% ({qualityReport.withPhotoCount}/{qualityReport.totalUniquePlayers})</span>
              </div>
              <div className="h-2 rounded-full bg-slate-800 overflow-hidden">
                <div className="h-full bg-sky-400 rounded-full transition-all" style={{ width: `${photoPct}%` }} />
              </div>
            </div>
            <div className="space-y-1.5">
              <div className="flex justify-between">
                <span className="text-slate-300 font-semibold">Verified Statistics Coverage</span>
                <span className="text-emerald-300 font-bold">{statsPct}% ({qualityReport.withStatsCount}/{qualityReport.totalUniquePlayers})</span>
              </div>
              <div className="h-2 rounded-full bg-slate-800 overflow-hidden">
                <div className="h-full bg-emerald-400 rounded-full transition-all" style={{ width: `${statsPct}%` }} />
              </div>
            </div>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-slate-800">
            <div className="text-[11px] text-slate-400">
              Shared names disambiguated by team: <b className="text-white">{qualityReport.sharedNameDisambiguatedCount}</b>
            </div>
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                className="btn-ghost !py-1.5 text-xs"
                onClick={() =>
                  downloadCsvFromRows(
                    'missing_player_photos.csv',
                    ['id', 'playerName', 'team', 'position', 'nationality', 'profileSourceUrl'],
                    qualityReport.missingPhotos || []
                  )
                }
              >
                <Download className="w-3.5 h-3.5" /> Download Missing Photos CSV ({qualityReport.missingPhotoCount})
              </button>
              <button
                type="button"
                className="btn-ghost !py-1.5 text-xs"
                onClick={() =>
                  downloadCsvFromRows(
                    'missing_player_stats.csv',
                    ['id', 'playerName', 'team', 'position', 'nationality'],
                    qualityReport.missingStats || []
                  )
                }
              >
                <Download className="w-3.5 h-3.5" /> Download Missing Stats CSV ({qualityReport.missingStatsCount})
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Bulk CSV/JSON Player Import + JSON Image Mapping */}
      <div className="grid lg:grid-cols-2 gap-5">
        <form onSubmit={handleBulkPlayerImport} className="broadcast-card p-5 space-y-4 border-sky-500/30">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="font-bold text-base flex items-center gap-2">
              <Upload className="w-4 h-4 text-sky-400" /> Bulk CSV / JSON Player Import
            </h2>
            <button type="button" onClick={downloadSampleCsv} className="btn-ghost !py-1 text-xs">
              CSV Template
            </button>
          </div>
          <p className="text-[11px] text-slate-400">
            Supports Kaggle-exported CSV or JSON arrays. Deduplicates by normalized name + team and preserves existing verified data.
          </p>
          <div className="grid sm:grid-cols-2 gap-3">
            <input
              type="file"
              accept=".csv,.json,text/csv,application/json"
              required
              className="input-dark sm:col-span-2 text-xs"
              onChange={(e) => setCsvFile(e.target.files?.[0] || null)}
            />
            <input
              className="input-dark text-xs"
              placeholder="Default Season"
              value={importSeason}
              onChange={(e) => setImportSeason(e.target.value)}
            />
            <select
              className="input-dark text-xs"
              value={importCategory}
              onChange={(e) => setImportCategory(e.target.value)}
            >
              <option value="ACTIVE_SQUAD">Active Squad</option>
              <option value="HISTORICAL">Historical</option>
            </select>
          </div>
          <button type="submit" disabled={importing || !csvFile} className="btn-blue text-xs">
            <Upload className="w-4 h-4" /> {importing ? 'Importing...' : 'Upload & Import Players'}
          </button>

          {importSummary && (
            <div className="space-y-3 pt-2 border-t border-slate-800">
              <div className="grid grid-cols-3 sm:grid-cols-6 gap-2 text-center text-xs">
                <div className="p-2 rounded-lg bg-navy-950"><div className="text-[10px] text-slate-500">Total</div><div className="font-bold text-white">{importSummary.totalRecords}</div></div>
                <div className="p-2 rounded-lg bg-emerald-500/15"><div className="text-[10px] text-emerald-300">New</div><div className="font-bold text-emerald-300">{importSummary.importedPlayers}</div></div>
                <div className="p-2 rounded-lg bg-sky-500/15"><div className="text-[10px] text-sky-300">Updated</div><div className="font-bold text-sky-300">{importSummary.updatedPlayers}</div></div>
                <div className="p-2 rounded-lg bg-amber-500/15"><div className="text-[10px] text-amber-300">Dup</div><div className="font-bold text-amber-300">{importSummary.duplicateSkipped}</div></div>
                <div className="p-2 rounded-lg bg-red-500/15"><div className="text-[10px] text-red-300">Invalid</div><div className="font-bold text-red-300">{importSummary.invalidRecords}</div></div>
                <div className="p-2 rounded-lg bg-slate-800"><div className="text-[10px] text-slate-400">No P/S</div><div className="font-bold text-slate-200">{importSummary.missingImages}/{importSummary.missingStats}</div></div>
              </div>
              {importSummary.errors?.length > 0 && (
                <div className="max-h-32 overflow-y-auto text-[11px] bg-red-950/30 border border-red-500/30 rounded-lg p-2 space-y-1 text-red-200">
                  {importSummary.errors.map((er, i) => (
                    <div key={i}>Row {er.rowNumber} ({er.playerName || '—'}): {er.reason}</div>
                  ))}
                </div>
              )}
            </div>
          )}
        </form>

        <form onSubmit={handleImageJsonImport} className="broadcast-card p-5 space-y-4 border-violet-500/30">
          <h2 className="font-bold text-base flex items-center gap-2">
            <ImageIcon className="w-4 h-4 text-violet-400" /> Verified Image-Mapping Upload (JSON)
          </h2>
          <p className="text-[11px] text-slate-400">
            Upload a JSON array of <code>{'{ playerName, team, imageUrl, sourceNote, profileSourceUrl }'}</code>. Matches strictly by normalized name & team — never assigns random images.
          </p>
          <input
            type="file"
            accept=".json,application/json"
            required
            className="input-dark text-xs"
            onChange={(e) => setImageJsonFile(e.target.files?.[0] || null)}
          />
          <button type="submit" disabled={importingImages || !imageJsonFile} className="btn-primary text-xs">
            <ImageIcon className="w-4 h-4" /> {importingImages ? 'Matching Photos...' : 'Apply Verified Photo Mappings'}
          </button>

          {imageImportSummary && (
            <div className="space-y-2 pt-2 border-t border-slate-800 text-xs">
              <div className="grid grid-cols-4 gap-2 text-center">
                <div className="p-2 rounded-lg bg-navy-950"><div className="text-[10px] text-slate-500">Submitted</div><div className="font-bold text-white">{imageImportSummary.totalSubmitted}</div></div>
                <div className="p-2 rounded-lg bg-emerald-500/15"><div className="text-[10px] text-emerald-300">Matched</div><div className="font-bold text-emerald-300">{imageImportSummary.matched}</div></div>
                <div className="p-2 rounded-lg bg-amber-500/15"><div className="text-[10px] text-amber-300">Unmatched</div><div className="font-bold text-amber-300">{imageImportSummary.unmatched}</div></div>
                <div className="p-2 rounded-lg bg-red-500/15"><div className="text-[10px] text-red-300">Invalid URL</div><div className="font-bold text-red-300">{imageImportSummary.invalidUrls}</div></div>
              </div>
              {imageImportSummary.unmatchedNames?.length > 0 && (
                <div className="text-[11px] text-amber-200 bg-amber-500/10 border border-amber-500/25 rounded-lg p-2">
                  Unmatched: {imageImportSummary.unmatchedNames.join(', ')}
                </div>
              )}
            </div>
          )}
        </form>
      </div>

      {/* Add Player Form */}
      <form onSubmit={handleCreatePlayer} className="broadcast-card p-5 space-y-4">
        <h2 className="font-bold text-base flex items-center gap-2">
          <Plus className="w-4 h-4 text-orange-400" /> Add New Player
        </h2>
        <div className="grid sm:grid-cols-2 lg:grid-cols-4 gap-3">
          <input required className="input-dark" placeholder="Player Name" value={form.playerName} onChange={(e) => setForm({ ...form, playerName: e.target.value })} />
          <input required type="number" className="input-dark" placeholder="Age" value={form.age} onChange={(e) => setForm({ ...form, age: e.target.value })} />
          <input required className="input-dark" placeholder="Nationality" value={form.nationality} onChange={(e) => setForm({ ...form, nationality: e.target.value })} />
          <select className="input-dark" value={form.position} onChange={(e) => setForm({ ...form, position: e.target.value })}>
            <option value="RAIDER">Raider</option>
            <option value="DEFENDER">Defender</option>
            <option value="ALL_ROUNDER">All-Rounder</option>
          </select>
          <input className="input-dark" placeholder="Previous Team" value={form.previousTeam} onChange={(e) => setForm({ ...form, previousTeam: e.target.value })} />
          <input required type="number" className="input-dark" placeholder="Base Price (₹L)" value={form.basePrice} onChange={(e) => setForm({ ...form, basePrice: e.target.value })} />
          <input className="input-dark lg:col-span-2" placeholder="Verified Image URL (optional)" value={form.profileImageUrl} onChange={(e) => setForm({ ...form, profileImageUrl: e.target.value })} />
          <input className="input-dark lg:col-span-2" placeholder="Strengths" value={form.strengths} onChange={(e) => setForm({ ...form, strengths: e.target.value })} />
          <input className="input-dark lg:col-span-2" placeholder="Weaknesses" value={form.weaknesses} onChange={(e) => setForm({ ...form, weaknesses: e.target.value })} />
        </div>
        <button type="submit" className="btn-primary text-xs">
          <Plus className="w-4 h-4" /> Create Player
        </button>
      </form>

      {/* Player Table */}
      <div className="broadcast-card overflow-x-auto">
        <table className="w-full text-xs text-left">
          <thead className="bg-navy-950/80 uppercase text-slate-400">
            <tr>
              <th className="px-4 py-3">Player</th>
              <th className="px-4 py-3">Position</th>
              <th className="px-4 py-3">Base</th>
              <th className="px-4 py-3">Rating</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3 text-right">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-800/70">
            {players.map((p) => (
              <tr key={p.id}>
                <td className="px-4 py-2.5 flex items-center gap-2 font-bold text-white">
                  <PlayerAvatar src={p.profileImageUrl} name={p.playerName} position={p.position} size="sm" />
                  {p.playerName}
                </td>
                <td className="px-4 py-2.5">{p.position}</td>
                <td className="px-4 py-2.5">{formatInrLakhs(p.basePrice)}</td>
                <td className="px-4 py-2.5 font-bold text-amber-300">
                  {Number(p.rating?.overallRating ?? 0).toFixed(1)}
                </td>
                <td className="px-4 py-2.5">{p.status}</td>
                <td className="px-4 py-2.5 text-right">
                  <button onClick={() => handlePhotoUpdate(p)} className="btn-ghost !py-1 !px-2.5 text-[11px]">
                    Update Photo
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

