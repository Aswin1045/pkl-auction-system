import React, { useEffect, useState } from 'react';
import { History } from 'lucide-react';
import { AuctionAPI } from '../api/client';
import { formatInrLakhs } from '../utils/format';

export default function AuctionHistoryPage() {
  const [auctions, setAuctions] = useState([]);

  useEffect(() => {
    AuctionAPI.list().then(setAuctions).catch(() => {});
  }, []);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="font-display text-3xl sm:text-4xl font-extrabold uppercase tracking-wide flex items-center gap-2">
          <History className="w-8 h-8 text-sky-400" /> Auction History & Bid Log
        </h1>
        <p className="text-sm text-slate-400">Chronological audit trail of auction sessions and placed bids</p>
      </div>

      {auctions.map((a) => (
        <div key={a.id} className="broadcast-card p-5 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <h2 className="font-bold text-lg text-white">{a.title}</h2>
              <div className="text-xs text-slate-400">
                {a.season} • Status: <b className="text-sky-300">{a.status}</b> • Sold: {a.soldCount} • Unsold: {a.unsoldCount}
              </div>
            </div>
            <span className="px-2.5 py-1 rounded-full bg-navy-950 border border-slate-700 text-xs font-bold text-slate-300">
              Increment: {formatInrLakhs(a.bidIncrement)}
            </span>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-xs text-left">
              <thead className="bg-navy-950/70 uppercase text-slate-400">
                <tr>
                  <th className="px-3 py-2">Time</th>
                  <th className="px-3 py-2">Player</th>
                  <th className="px-3 py-2">Franchise</th>
                  <th className="px-3 py-2 text-right">Bid Amount</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800/70">
                {a.recentBids.length === 0 ? (
                  <tr>
                    <td colSpan={4} className="px-3 py-6 text-center text-slate-500">
                      No bids recorded in this session yet.
                    </td>
                  </tr>
                ) : (
                  a.recentBids.map((b) => (
                    <tr key={b.id}>
                      <td className="px-3 py-2 text-slate-400">
                        {new Date(b.placedAt).toLocaleString()}
                      </td>
                      <td className="px-3 py-2 font-bold text-white">{b.playerName}</td>
                      <td className="px-3 py-2 text-sky-300">{b.teamName}</td>
                      <td className="px-3 py-2 text-right font-bold text-orange-300">
                        {formatInrLakhs(b.amount)}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      ))}
    </div>
  );
}

