import React, { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  Users,
  Radio,
  BarChart3,
  Brain,
  Sparkles,
  Shield,
  History,
  Trophy,
  Settings,
  LogOut,
  LogIn,
  Menu,
  X,
  Flame,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

const navSections = [
  {
    title: 'Broadcast',
    items: [
      { to: '/play', label: 'PLAY (Create / Join)', icon: Flame, badge: 'NEW' },
      { to: '/multiplayer', label: 'Multiplayer Lobby Hub', icon: Users },
      { to: '/auction', label: 'Live Auction Room', icon: Radio, badge: 'LIVE' },
      { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
      { to: '/results', label: 'Auction Results', icon: Trophy },
      { to: '/history', label: 'Auction History', icon: History },
    ],
  },
  {
    title: 'Scouting & AI',
    items: [
      { to: '/players', label: 'Player Database', icon: Users },
      { to: '/ratings', label: 'Rating Analysis', icon: BarChart3 },
      { to: '/ml/price-prediction', label: 'AI Price Prediction', icon: Brain },
      { to: '/ai/recommendations', label: 'AI Recommendations', icon: Sparkles },
    ],
  },
  {
    title: 'Franchises & Admin',
    items: [
      { to: '/teams', label: 'Team Management', icon: Shield },
      { to: '/admin', label: 'Admin Dashboard', icon: Settings },
      { to: '/admin/config', label: 'Auction Config', icon: Flame },
    ],
  },
];

export default function Layout({ children }) {
  const { user, logout, isAdmin } = useAuth();
  const [open, setOpen] = useState(false);
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/');
  };

  return (
    <div className="min-h-screen flex bg-transparent text-slate-100">
      {/* Mobile backdrop */}
      {open && (
        <div
          className="fixed inset-0 z-40 bg-black/70 lg:hidden"
          onClick={() => setOpen(false)}
        />
      )}

      {/* Sidebar */}
      <aside
        className={`fixed inset-y-0 left-0 z-50 w-64 bg-navy-950/95 border-r border-slate-800/80 backdrop-blur-xl flex flex-col transition-transform duration-200 lg:translate-x-0 lg:static ${
          open ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="flex items-center justify-between px-5 py-4 border-b border-slate-800/80">
          <Link to="/" className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-xl bg-gradient-to-br from-orange-500 to-amber-400 flex items-center justify-center shadow-glowOrange">
              <Flame className="w-5 h-5 text-slate-950" />
            </div>
            <div>
              <div className="font-display text-xl font-extrabold tracking-wide leading-none text-white">
                PKL <span className="text-orange-400">AI</span> AUCTION
              </div>
              <div className="text-[10px] uppercase tracking-[0.2em] text-sky-400 font-semibold">
                Pro Kabaddi Suite
              </div>
            </div>
          </Link>
          <button
            className="lg:hidden p-1.5 text-slate-400 hover:text-white"
            onClick={() => setOpen(false)}
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-5">
          {navSections.map((section) => (
            <div key={section.title}>
              <div className="px-3 mb-2 text-[10px] font-bold uppercase tracking-[0.18em] text-slate-500">
                {section.title}
              </div>
              <div className="space-y-1">
                {section.items.map(({ to, label, icon: Icon, badge }) => (
                  <NavLink
                    key={to}
                    to={to}
                    onClick={() => setOpen(false)}
                    className={({ isActive }) =>
                      `flex items-center justify-between px-3 py-2.5 rounded-xl text-sm font-medium transition ${
                        isActive
                          ? 'bg-gradient-to-r from-blue-600/30 to-sky-500/10 text-white border border-sky-500/40 shadow-sm'
                          : 'text-slate-400 hover:text-white hover:bg-navy-800/60 border border-transparent'
                      }`
                    }
                  >
                    <span className="flex items-center gap-2.5">
                      <Icon className="w-4 h-4" />
                      {label}
                    </span>
                    {badge && (
                      <span className="px-1.5 py-0.5 text-[9px] font-extrabold rounded bg-red-500/20 text-red-400 border border-red-500/40 animate-pulse">
                        {badge}
                      </span>
                    )}
                  </NavLink>
                ))}
              </div>
            </div>
          ))}
        </nav>

        <div className="p-4 border-t border-slate-800/80">
          {user ? (
            <div className="space-y-2.5">
              <div className="px-3 py-2 rounded-xl bg-navy-900 border border-slate-800">
                <div className="text-xs font-bold text-white truncate">{user.fullName}</div>
                <div className="text-[11px] text-sky-400 truncate">
                  {isAdmin ? 'Administrator' : user.teamName || 'Viewer'}
                </div>
              </div>
              <button onClick={handleLogout} className="btn-ghost w-full text-xs">
                <LogOut className="w-3.5 h-3.5" /> Sign Out
              </button>
            </div>
          ) : (
            <Link to="/auth" className="btn-primary w-full text-xs">
              <LogIn className="w-3.5 h-3.5" /> Sign In / Register
            </Link>
          )}
        </div>
      </aside>

      {/* Main Content */}
      <div className="flex-1 flex flex-col min-w-0">
        <header className="sticky top-0 z-30 h-14 px-4 lg:px-6 flex items-center justify-between border-b border-slate-800/80 bg-navy-950/85 backdrop-blur-md">
          <div className="flex items-center gap-3">
            <button
              className="lg:hidden p-2 rounded-lg text-slate-300 hover:bg-navy-800"
              onClick={() => setOpen(true)}
            >
              <Menu className="w-5 h-5" />
            </button>
            <div className="flex items-center gap-2 text-xs text-slate-400">
              <span className="inline-block w-2 h-2 rounded-full bg-emerald-400 animate-pulse" />
              <span className="font-semibold text-slate-200 hidden sm:inline">
                PKL Broadcast Engine
              </span>
              <span className="hidden md:inline text-slate-500">
                • Highest Valid Bid Wins • AI Recommendations Advisory Only
              </span>
            </div>
          </div>

          <div className="flex items-center gap-2">
            <Link to="/auction" className="btn-primary !py-1.5 !px-3 text-xs">
              <Radio className="w-3.5 h-3.5" /> Live Room
            </Link>
          </div>
        </header>

        <main className="flex-1 p-4 lg:p-6 max-w-[1600px] w-full mx-auto">{children}</main>
      </div>
    </div>
  );
}

