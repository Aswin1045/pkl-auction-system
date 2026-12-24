import axios from 'axios';

const API_BASE = import.meta.env.VITE_API_BASE_URL || '';

export const api = axios.create({
  baseURL: `${API_BASE}/api`,
  timeout: 15000,
});

api.interceptors.request.use((config) => {
  const url = config.url || '';
  const isAuthEntry = url.includes('/auth/login') || url.includes('/auth/register');
  const token = localStorage.getItem('pkl_token');
  if (token && !isAuthEntry) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

export function getWsEndpoint() {
  if (API_BASE) return `${API_BASE}/ws-auction`;
  return '/ws-auction';
}

export const AuthAPI = {
  login: (data) => api.post('/auth/login', data).then((r) => r.data),
  register: (data) => api.post('/auth/register', data).then((r) => r.data),
  me: () => api.get('/auth/me').then((r) => r.data),
};

export const PlayerAPI = {
  list: (params) => api.get('/players', { params }).then((r) => r.data),
  get: (id) => api.get(`/players/${id}`).then((r) => r.data),
  stats: (id) => api.get(`/players/${id}/statistics`).then((r) => r.data),
  seasons: (id) => api.get(`/players/${id}/seasons`).then((r) => r.data),
  rating: (id) => api.get(`/players/${id}/rating`).then((r) => r.data),
  create: (data) => api.post('/players', data).then((r) => r.data),
  update: (id, data) => api.put(`/players/${id}`, data).then((r) => r.data),
  updateStats: (id, data) => api.put(`/players/${id}/statistics`, data).then((r) => r.data),
  remove: (id) => api.delete(`/players/${id}`),
};

export const DashboardAPI = {
  summary: (season = 'ALL') => api.get('/dashboard/summary', { params: { season } }).then((r) => r.data),
};

export const ImportAPI = {
  uploadCsv: (file, season = 'Season 11', rosterCategory = 'ACTIVE_SQUAD') => {
    const fd = new FormData();
    fd.append('file', file);
    fd.append('season', season);
    fd.append('rosterCategory', rosterCategory);
    return api.post('/admin/import/players', fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }).then((r) => r.data);
  },
  uploadJson: (records, season = 'Season 11', rosterCategory = 'ACTIVE_SQUAD') =>
    api.post('/admin/import/players/json', records, {
      params: { season, rosterCategory },
    }).then((r) => r.data),
  dataQualityReport: () => api.get('/admin/data-quality-report').then((r) => r.data),
  importImages: (mappings) => api.post('/admin/import/images', mappings).then((r) => r.data),
};

export const RatingAPI = {
  getConfig: () => api.get('/ratings/config').then((r) => r.data),
  updateConfig: (data) => api.put('/ratings/config', data).then((r) => r.data),
  recalculate: () => api.post('/ratings/recalculate').then((r) => r.data),
};

export const TeamAPI = {
  list: () => api.get('/teams').then((r) => r.data),
  get: (id) => api.get(`/teams/${id}`).then((r) => r.data),
  squad: (id) => api.get(`/teams/${id}/squad`).then((r) => r.data),
  squadRules: () => api.get('/teams/squad-rules').then((r) => r.data),
  squadValidation: () => api.get('/teams/squad-validation').then((r) => r.data),
  update: (id, data) => api.put(`/teams/${id}`, data).then((r) => r.data),
};

export const AuctionAPI = {
  list: () => api.get('/auctions').then((r) => r.data),
  get: (id) => api.get(`/auctions/${id}`).then((r) => r.data),
  results: () => api.get('/auctions/results').then((r) => r.data),
  create: (data) => api.post('/auctions', data).then((r) => r.data),
  start: (id) => api.post(`/auctions/${id}/start`).then((r) => r.data),
  updateConfig: (id, data) => api.put(`/auctions/${id}/config`, data).then((r) => r.data),
  nextPlayer: (id) => api.post(`/auctions/${id}/next-player`).then((r) => r.data),
  sell: (id) => api.post(`/auctions/${id}/sell`).then((r) => r.data),
  unsold: (id) => api.post(`/auctions/${id}/unsold`).then((r) => r.data),
  updateTimer: (id, timerSeconds) => api.put(`/auctions/${id}/timer`, { timerSeconds }).then((r) => r.data),
  resetTimer: (id) => api.post(`/auctions/${id}/reset-timer`).then((r) => r.data),
  placeBid: (data) => api.post('/bids', data).then((r) => r.data),
};

export const MlAPI = {
  modelInfo: () => api.get('/ml/model-info').then((r) => r.data),
  predictPrice: (playerId) => api.post('/ml/predict-price', { playerId }).then((r) => r.data),
  predictPerformance: (playerId) => api.post('/ml/predict-performance', { playerId }).then((r) => r.data),
  refreshAll: () => api.post('/ml/refresh-all').then((r) => r.data),
};

export const AiAPI = {
  teamSuitability: (playerId) => api.get('/ai/team-suitability', { params: { playerId } }).then((r) => r.data),
  recommendForTeam: (teamId, topK = 10) => api.get('/ai/recommendation', { params: { teamId, topK } }).then((r) => r.data),
  draftAssign: (auctionId, playerId) => api.post('/ai/draft-assignment', { auctionId, playerId }).then((r) => r.data),
};

export const NotificationAPI = {
  recent: () => api.get('/notifications').then((r) => r.data),
};

export const RoomAPI = {
  listPublic: () => api.get('/rooms/public').then((r) => r.data),
  listMine: () => api.get('/rooms/mine').then((r) => r.data),
  preview: (code) => api.get(`/rooms/code/${encodeURIComponent(code)}`).then((r) => r.data),
  getState: (code) => api.get(`/rooms/${encodeURIComponent(code)}`).then((r) => r.data),
  create: (data) => api.post('/rooms', data).then((r) => r.data),
  quickCreate: (data) => api.post('/rooms/quick-create', data).then((r) => r.data),
  join: (code) => api.post(`/rooms/${encodeURIComponent(code)}/join`).then((r) => r.data),
  quickJoin: (code, data) => api.post(`/rooms/${encodeURIComponent(code)}/quick-join`, data).then((r) => r.data),
  evaluate: (code, params) => api.get(`/rooms/${encodeURIComponent(code)}/evaluation`, { params }).then((r) => r.data),
  reconnect: (code) => api.post(`/rooms/${encodeURIComponent(code)}/reconnect`).then((r) => r.data),
  leave: (code) => api.post(`/rooms/${encodeURIComponent(code)}/leave`).then((r) => r.data),
  selectTeam: (code, teamId) => api.post(`/rooms/${encodeURIComponent(code)}/team`, { teamId }).then((r) => r.data),
  setReady: (code, ready) => api.post(`/rooms/${encodeURIComponent(code)}/ready`, { ready }).then((r) => r.data),
  kick: (code, participantId) => api.post(`/rooms/${encodeURIComponent(code)}/kick/${participantId}`).then((r) => r.data),
  start: (code) => api.post(`/rooms/${encodeURIComponent(code)}/start`).then((r) => r.data),
  pause: (code) => api.post(`/rooms/${encodeURIComponent(code)}/pause`).then((r) => r.data),
  resume: (code) => api.post(`/rooms/${encodeURIComponent(code)}/resume`).then((r) => r.data),
  skip: (code) => api.post(`/rooms/${encodeURIComponent(code)}/skip`).then((r) => r.data),
  nextPlayer: (code) => api.post(`/rooms/${encodeURIComponent(code)}/next-player`).then((r) => r.data),
  sell: (code) => api.post(`/rooms/${encodeURIComponent(code)}/sell`).then((r) => r.data),
  unsold: (code) => api.post(`/rooms/${encodeURIComponent(code)}/unsold`).then((r) => r.data),
  updateTimer: (code, timerSeconds) => api.put(`/rooms/${encodeURIComponent(code)}/timer`, { timerSeconds }).then((r) => r.data),
  resetTimer: (code) => api.post(`/rooms/${encodeURIComponent(code)}/reset-timer`).then((r) => r.data),
  end: (code, force = false) => api.post(`/rooms/${encodeURIComponent(code)}/end`, null, { params: { force } }).then((r) => r.data),
  squadValidation: (code) => api.get(`/rooms/${encodeURIComponent(code)}/squad-validation`).then((r) => r.data),
  placeBid: (code, data) => api.post(`/rooms/${encodeURIComponent(code)}/bids`, data).then((r) => r.data),
  sendChat: (code, content) => api.post(`/rooms/${encodeURIComponent(code)}/chat`, { content }).then((r) => r.data),
};

