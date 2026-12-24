import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ShieldCheck, LogIn, UserPlus, AlertCircle } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { TeamAPI } from '../api/client';

export default function AuthPage() {
  const [mode, setMode] = useState('login');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState('VIEWER');
  const [teamId, setTeamId] = useState('');
  const [teams, setTeams] = useState([]);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const { login, register } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    TeamAPI.list().then(setTeams).catch(() => {});
  }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      if (mode === 'login') {
        await login(email, password);
      } else {
        await register({
          fullName: fullName.trim(),
          email: email.trim(),
          password,
          role,
          teamId: teamId ? Number(teamId) : null,
        });
      }
      navigate('/auction');
    } catch (err) {
      const data = err.response?.data;
      if (data?.details && typeof data.details === 'object') {
        const detailMsg = Object.entries(data.details)
          .map(([field, msg]) => `${field}: ${msg}`)
          .join(' • ');
        setError(detailMsg || data.message);
      } else if (data?.message) {
        setError(data.message);
      } else if (typeof data === 'string' && data.trim()) {
        setError(data.trim());
      } else if (err.response?.status) {
        setError(`Request failed (HTTP ${err.response.status}). Check backend logs.`);
      } else {
        setError(err.message || 'Network error — verify backend is running on port 8081.');
      }
    } finally {
      setSubmitting(false);
    }
  };

  const fillDemo = (demoEmail, demoPass) => {
    setMode('login');
    setEmail(demoEmail);
    setPassword(demoPass);
    setError('');
  };

  return (
    <div className="max-w-lg mx-auto py-8">
      <div className="broadcast-card p-7 space-y-6">
        <div className="text-center space-y-1.5">
          <div className="inline-flex items-center justify-center w-12 h-12 rounded-2xl bg-sky-500/15 border border-sky-500/35 text-sky-400 mb-1">
            <ShieldCheck className="w-6 h-6" />
          </div>
          <h1 className="font-display text-3xl font-extrabold uppercase tracking-wide">
            {mode === 'login' ? 'Sign In to Broadcast Hub' : 'Create Auction Account'}
          </h1>
          <p className="text-xs text-slate-400">
            JWT-secured access for Admins, Franchise Managers & Analysts
          </p>
        </div>

        <div className="grid grid-cols-2 gap-1 p-1 rounded-xl bg-navy-950 border border-slate-800">
          <button
            type="button"
            onClick={() => setMode('login')}
            className={`py-2 text-xs font-bold rounded-lg transition ${
              mode === 'login' ? 'bg-blue-600 text-white' : 'text-slate-400 hover:text-white'
            }`}
          >
            Login
          </button>
          <button
            type="button"
            onClick={() => setMode('register')}
            className={`py-2 text-xs font-bold rounded-lg transition ${
              mode === 'register' ? 'bg-blue-600 text-white' : 'text-slate-400 hover:text-white'
            }`}
          >
            Register
          </button>
        </div>

        {error && (
          <div className="flex items-start gap-2 p-3 rounded-xl bg-red-500/15 border border-red-500/40 text-red-300 text-xs">
            <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
            <span>{error}</span>
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          {mode === 'register' && (
            <div>
              <label className="block text-xs font-semibold text-slate-300 mb-1.5">Full Name</label>
              <input
                required
                className="input-dark"
                placeholder="e.g. Arjun Verma"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
              />
            </div>
          )}

          <div>
            <label className="block text-xs font-semibold text-slate-300 mb-1.5">Email Address</label>
            <input
              required
              type="email"
              className="input-dark"
              placeholder="name@pklauction.ai"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-300 mb-1.5">Password</label>
            <input
              required
              minLength={6}
              type="password"
              className="input-dark"
              placeholder="••••••••"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
          </div>

          {mode === 'register' && (
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-semibold text-slate-300 mb-1.5">Role</label>
                <select className="input-dark" value={role} onChange={(e) => setRole(e.target.value)}>
                  <option value="VIEWER">Viewer / Analyst</option>
                  <option value="TEAM_OWNER">Team Owner / Bidder</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-300 mb-1.5">
                  Franchise (Optional)
                </label>
                <select
                  className="input-dark"
                  value={teamId}
                  onChange={(e) => setTeamId(e.target.value)}
                >
                  <option value="">None</option>
                  {teams.map((t) => (
                    <option key={t.id} value={t.id}>
                      {t.teamName}
                    </option>
                  ))}
                </select>
              </div>
            </div>
          )}

          <button type="submit" disabled={submitting} className="btn-primary w-full">
            {mode === 'login' ? (
              <>
                <LogIn className="w-4 h-4" /> {submitting ? 'Signing In...' : 'Sign In'}
              </>
            ) : (
              <>
                <UserPlus className="w-4 h-4" /> {submitting ? 'Creating Account...' : 'Create Account'}
              </>
            )}
          </button>
        </form>

        <div className="pt-4 border-t border-slate-800 space-y-2">
          <div className="text-[11px] font-bold uppercase tracking-wider text-slate-500">
            Quick Demo Credentials (Dev Seed)
          </div>
          <div className="grid sm:grid-cols-2 gap-2">
            <button
              type="button"
              onClick={() => fillDemo('admin@pklauction.ai', 'Admin@123')}
              className="btn-ghost text-xs justify-start"
            >
              <span className="text-orange-400 font-bold">Admin:</span> admin@pklauction.ai
            </button>
            <button
              type="button"
              onClick={() => fillDemo('owner@tamilthalaivas.demo', 'Owner@123')}
              className="btn-ghost text-xs justify-start"
            >
              <span className="text-sky-400 font-bold">Owner:</span> Tamil Thalaivas
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}

