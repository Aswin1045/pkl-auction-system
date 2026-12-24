import React, { useEffect, useState } from 'react';
import { Brain, AlertTriangle, RefreshCw } from 'lucide-react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer } from 'recharts';
import { MlAPI, PlayerAPI } from '../api/client';
import { ProvenanceBadge } from '../components/RatingGauge';
import { formatInrLakhs } from '../utils/format';

export default function PricePredictionPage() {
  const [modelInfo, setModelInfo] = useState(null);
  const [players, setPlayers] = useState([]);
  const [selectedId, setSelectedId] = useState('');
  const [prediction, setPrediction] = useState(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    MlAPI.modelInfo().then(setModelInfo).catch(() => {});
    PlayerAPI.list({ sortBy: 'rating', sortDir: 'desc' }).then((list) => {
      setPlayers(list);
      if (list.length > 0) setSelectedId(String(list[0].id));
    });
  }, []);

  const runPredict = async (pid = selectedId) => {
    if (!pid) return;
    setBusy(true);
    try {
      const res = await MlAPI.predictPrice(Number(pid));
      setPrediction(res);
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    if (selectedId) runPredict(selectedId);
  }, [selectedId]);

  const importanceData = (modelInfo?.feature_importance || []).slice(0, 8).map((f) => ({
    feature: f.feature.replace(/_/g, ' '),
    importance: Number((f.importance * 100).toFixed(1)),
  }));

  const breakdownData = Object.entries(prediction?.modelBreakdown || {}).map(([model, val]) => ({
    model: model.replace('Regressor', ''),
    price: Number(val),
  }));

  return (
    <div className="space-y-6">
      <div>
        <h1 className="font-display text-3xl sm:text-4xl font-extrabold uppercase tracking-wide flex items-center gap-2">
          <Brain className="w-8 h-8 text-violet-400" /> AI Auction Price Prediction
        </h1>
        <p className="text-sm text-slate-400">
          Linear (Ridge), Random Forest, and XGBoost regression models with transparent metrics & uncertainty ranges
        </p>
      </div>

      {/* Honesty Notice */}
      {modelInfo?.data_honesty_notice && (
        <div className="p-4 rounded-xl bg-amber-500/10 border border-amber-500/35 text-xs text-amber-200 flex items-start gap-2.5">
          <AlertTriangle className="w-5 h-5 shrink-0 mt-0.5 text-amber-400" />
          <div>
            <div className="font-bold uppercase text-amber-300 mb-0.5">Model Data Transparency Notice</div>
            {modelInfo.data_honesty_notice}
          </div>
        </div>
      )}

      {/* Model Comparison Cards */}
      <div className="grid md:grid-cols-3 gap-4">
        {(modelInfo?.price_models || []).length > 0 ? (
          modelInfo.price_models.map((m) => (
            <div key={m.model_name} className="broadcast-card p-4 space-y-2">
              <div className="flex items-center justify-between">
                <span className="font-bold text-white">{m.model_name}</span>
                {modelInfo.best_price_model === m.model_name && (
                  <span className="px-2 py-0.5 rounded bg-emerald-500/20 text-emerald-300 text-[10px] font-bold">
                    BEST RMSE
                  </span>
                )}
              </div>
              <div className="grid grid-cols-3 gap-2 text-center pt-1">
                <div className="p-2 rounded-lg bg-navy-950">
                  <div className="text-[10px] text-slate-500">MAE</div>
                  <div className="font-bold text-sky-300">₹{m.mae}L</div>
                </div>
                <div className="p-2 rounded-lg bg-navy-950">
                  <div className="text-[10px] text-slate-500">RMSE</div>
                  <div className="font-bold text-orange-300">₹{m.rmse}L</div>
                </div>
                <div className="p-2 rounded-lg bg-navy-950">
                  <div className="text-[10px] text-slate-500">R²</div>
                  <div className="font-bold text-white">{m.r2}</div>
                </div>
              </div>
              {m.notes && <div className="text-[10px] text-slate-400">{m.notes}</div>}
            </div>
          ))
        ) : (
          <div className="md:col-span-3 broadcast-card p-4 text-sm text-slate-400">
            Status: <b>{modelInfo?.status || 'Loading'}</b> — {modelInfo?.best_price_model}
          </div>
        )}
      </div>

      {/* Interactive Player Price Predictor */}
      <div className="grid lg:grid-cols-12 gap-5">
        <div className="lg:col-span-7 broadcast-card p-5 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h2 className="font-bold text-base">Run Player Price Prediction</h2>
            <ProvenanceBadge source="AI_PREDICTED" />
          </div>

          <div className="flex gap-2">
            <select
              className="input-dark"
              value={selectedId}
              onChange={(e) => setSelectedId(e.target.value)}
            >
              {players.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.playerName} ({p.position}) — Base {formatInrLakhs(p.basePrice)}
                </option>
              ))}
            </select>
            <button onClick={() => runPredict()} disabled={busy} className="btn-blue shrink-0">
              <RefreshCw className={`w-4 h-4 ${busy ? 'animate-spin' : ''}`} /> Predict
            </button>
          </div>

          {prediction && (
            <div className="space-y-4 pt-2">
              <div className="grid sm:grid-cols-3 gap-3">
                <div className="p-4 rounded-xl bg-violet-500/15 border border-violet-500/40">
                  <div className="text-[10px] uppercase text-violet-300 font-bold">Ensemble Prediction</div>
                  <div className="font-display text-4xl font-extrabold text-white mt-1">
                    {formatInrLakhs(prediction.predictedPriceLakhs)}
                  </div>
                </div>
                <div className="p-4 rounded-xl bg-navy-950 border border-slate-800">
                  <div className="text-[10px] uppercase text-slate-400 font-bold">Expected Range</div>
                  <div className="font-bold text-lg text-sky-300 mt-1">
                    {formatInrLakhs(prediction.priceRangeLowLakhs)} – {formatInrLakhs(prediction.priceRangeHighLakhs)}
                  </div>
                  <div className="text-[10px] text-slate-500 mt-0.5">
                    Mode: {prediction.predictionMode}
                  </div>
                </div>
                <div className="p-4 rounded-xl bg-navy-950 border border-slate-800">
                  <div className="text-[10px] uppercase text-slate-400 font-bold">Uncertainty (±)</div>
                  <div className="font-bold text-lg text-orange-300 mt-1">
                    {formatInrLakhs(prediction.uncertaintyStdLakhs)}
                  </div>
                  <div className="text-[10px] text-slate-500 mt-0.5">Best: {prediction.bestModel}</div>
                </div>
              </div>

              {breakdownData.length > 0 && (
                <div className="h-52">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={breakdownData}>
                      <XAxis dataKey="model" stroke="#94A3B8" fontSize={12} />
                      <YAxis stroke="#94A3B8" fontSize={12} />
                      <Tooltip
                        contentStyle={{ backgroundColor: '#070F22', borderColor: '#334155', borderRadius: '10px' }}
                      />
                      <Bar dataKey="price" name="Predicted (₹L)" fill="#8B5CF6" radius={[6, 6, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              )}
            </div>
          )}
        </div>

        <div className="lg:col-span-5 broadcast-card p-5 space-y-3">
          <h2 className="font-bold text-base">Feature Importance (Random Forest)</h2>
          <div className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={importanceData} layout="vertical" margin={{ left: 30 }}>
                <XAxis type="number" stroke="#94A3B8" fontSize={11} unit="%" />
                <YAxis type="category" dataKey="feature" stroke="#94A3B8" fontSize={11} width={115} />
                <Tooltip
                  contentStyle={{ backgroundColor: '#070F22', borderColor: '#334155', borderRadius: '10px' }}
                />
                <Bar dataKey="importance" name="Importance %" fill="#F97316" radius={[0, 6, 6, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>
    </div>
  );
}

