import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import Layout from './components/Layout';
import LandingPage from './pages/LandingPage';
import AuthPage from './pages/AuthPage';
import DashboardPage from './pages/DashboardPage';
import PlayersPage from './pages/PlayersPage';
import PlayerProfilePage from './pages/PlayerProfilePage';
import RatingsAnalysisPage from './pages/RatingsAnalysisPage';
import PricePredictionPage from './pages/PricePredictionPage';
import RecommendationsPage from './pages/RecommendationsPage';
import LiveAuctionPage from './pages/LiveAuctionPage';
import TeamsPage from './pages/TeamsPage';
import TeamSquadPage from './pages/TeamSquadPage';
import AuctionHistoryPage from './pages/AuctionHistoryPage';
import AuctionResultsPage from './pages/AuctionResultsPage';
import AdminDashboardPage from './pages/AdminDashboardPage';
import AuctionConfigPage from './pages/AuctionConfigPage';
import MultiplayerHubPage from './pages/MultiplayerHubPage';
import MultiplayerRoomPage from './pages/MultiplayerRoomPage';
import PlayPage from './pages/PlayPage';
import RoomResultsPage from './pages/RoomResultsPage';

function WithLayout({ children }) {
  return <Layout>{children}</Layout>;
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<LandingPage />} />
          <Route path="/auth" element={<WithLayout><AuthPage /></WithLayout>} />
          <Route path="/dashboard" element={<WithLayout><DashboardPage /></WithLayout>} />
          <Route path="/players" element={<WithLayout><PlayersPage /></WithLayout>} />
          <Route path="/players/:id" element={<WithLayout><PlayerProfilePage /></WithLayout>} />
          <Route path="/ratings" element={<WithLayout><RatingsAnalysisPage /></WithLayout>} />
          <Route path="/ml/price-prediction" element={<WithLayout><PricePredictionPage /></WithLayout>} />
          <Route path="/ai/recommendations" element={<WithLayout><RecommendationsPage /></WithLayout>} />
          <Route path="/play" element={<WithLayout><PlayPage /></WithLayout>} />
          <Route path="/multiplayer" element={<WithLayout><MultiplayerHubPage /></WithLayout>} />
          <Route path="/rooms/:code" element={<WithLayout><MultiplayerRoomPage /></WithLayout>} />
          <Route path="/rooms/:code/results" element={<WithLayout><RoomResultsPage /></WithLayout>} />
          <Route path="/join/:code" element={<WithLayout><MultiplayerRoomPage /></WithLayout>} />
          <Route path="/auction" element={<WithLayout><LiveAuctionPage /></WithLayout>} />
          <Route path="/teams" element={<WithLayout><TeamsPage /></WithLayout>} />
          <Route path="/teams/:id" element={<WithLayout><TeamSquadPage /></WithLayout>} />
          <Route path="/history" element={<WithLayout><AuctionHistoryPage /></WithLayout>} />
          <Route path="/results" element={<WithLayout><AuctionResultsPage /></WithLayout>} />
          <Route path="/admin" element={<WithLayout><AdminDashboardPage /></WithLayout>} />
          <Route path="/admin/config" element={<WithLayout><AuctionConfigPage /></WithLayout>} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}

