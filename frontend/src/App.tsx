import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import ProtectedRoute from './components/Auth/ProtectedRoute';
import LoginPage from './components/Auth/LoginPage';
import Layout from './components/Layout/Layout';
import DashboardPage from './components/Dashboard/DashboardPage';
import AttendancePage from './components/Attendance/AttendancePage';
import MarksPage from './components/Marks/MarksPage';
import TimetablePage from './components/Timetable/TimetablePage';
import CalendarPage from './components/Calendar/CalendarPage';

// Placeholder pages for Phase 1 routing structure
const PlaceholderPage = ({ title }: { title: string }) => (
  <div className="glass-panel p-6 rounded-2xl h-full flex items-center justify-center">
    <h2 className="text-2xl text-slate-400 font-medium">{title} Page Under Construction</h2>
  </div>
);

const App: React.FC = () => {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          {/* Public Route */}
          <Route path="/login" element={<LoginPage />} />

          {/* Protected Routes Wrapper */}
          <Route
            element={
              <ProtectedRoute>
                <Layout />
              </ProtectedRoute>
            }
          >
            <Route path="/dashboard" element={<DashboardPage />} />
            <Route path="/attendance" element={<AttendancePage />} />
            <Route path="/marks" element={<MarksPage />} />
            <Route path="/timetable" element={<TimetablePage />} />
            <Route path="/calendar" element={<CalendarPage />} />
            <Route path="/notifications" element={<PlaceholderPage title="Notifications Archive" />} />
            <Route path="/profile" element={<PlaceholderPage title="Profile Settings" />} />
          </Route>

          {/* Redirect to login by default */}
          <Route path="*" element={<Navigate to="/login" replace />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  );
};

export default App;
