import React, { useContext } from 'react';
import { Outlet, useNavigate, useLocation, Link } from 'react-router-dom';
import { AuthContext } from '../../context/AuthContext';
import { BookOpen, Calendar, LayoutDashboard, LogOut, FileText } from 'lucide-react';
import { motion } from 'framer-motion';
import NotificationCenter from '../Notifications/NotificationCenter';

const Layout: React.FC = () => {
  const { logout, username } = useContext(AuthContext);
  const navigate = useNavigate();
  const location = useLocation();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const navItems = [
    { path: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
    { path: '/attendance', label: 'Attendance', icon: FileText },
    { path: '/marks', label: 'Grades & Marks', icon: BookOpen },
    { path: '/timetable', label: 'Timetable', icon: Calendar },
    { path: '/calendar', label: 'Calendar', icon: Calendar },
  ];

  return (
    <div className="min-h-screen bg-[var(--color-base-100)] flex text-slate-100">
      {/* Sidebar */}
      <motion.aside 
        initial={{ x: -250 }}
        animate={{ x: 0 }}
        className="w-64 bg-slate-900 border-r border-slate-800 flex flex-col hidden md:flex"
      >
        <div className="h-16 flex items-center px-6 border-b border-slate-800">
          <div className="w-8 h-8 rounded-lg bg-gradient-to-tr from-primary to-accent flex items-center justify-center mr-3 shadow-md shadow-primary/20">
            <BookOpen className="w-4 h-4 text-white" />
          </div>
          <span className="font-bold text-lg tracking-wide text-transparent bg-clip-text bg-gradient-to-r from-white to-slate-400">Student Portal</span>
        </div>
        
        <nav className="flex-1 py-6 px-4 space-y-2 overflow-y-auto hidden-scrollbar">
          {navItems.map((item) => {
            const Icon = item.icon;
            const isActive = location.pathname.startsWith(item.path);
            
            return (
              <Link
                key={item.path}
                to={item.path}
                className={`flex items-center space-x-3 px-4 py-3 rounded-xl transition-all duration-200 group ${
                  isActive 
                    ? 'bg-primary/10 text-primary font-medium' 
                    : 'text-slate-400 hover:bg-slate-800/50 hover:text-slate-200'
                }`}
              >
                <Icon className={`w-5 h-5 ${isActive ? 'text-primary' : 'text-slate-500 group-hover:text-slate-400'}`} />
                <span>{item.label}</span>
                {isActive && (
                  <motion.div layoutId="sidebar-active" className="absolute left-0 w-1 h-8 bg-primary rounded-r-md" />
                )}
              </Link>
            );
          })}
        </nav>

        <div className="p-4 border-t border-slate-800">
          <button
            onClick={handleLogout}
            className="flex items-center space-x-3 text-slate-400 hover:text-error hover:bg-error/10 w-full px-4 py-3 rounded-xl transition-colors"
          >
            <LogOut className="w-5 h-5" />
            <span>Sign Out</span>
          </button>
        </div>
      </motion.aside>

      {/* Main Content */}
      <main className="flex-1 flex flex-col min-w-0 overflow-hidden relative">
        {/* Top Header */}
        <header className="h-16 flex items-center justify-between px-8 bg-[var(--color-base-100)] border-b border-white/5 z-[60] sticky top-0 backdrop-blur-md bg-opacity-80">
          <div className="flex items-center md:hidden">
            <span className="font-bold text-lg tracking-wide text-white">Student Portal</span>
          </div>
          <div className="flex-1" />
          <div className="flex items-center space-x-6">
            <NotificationCenter />
            
            <div className="flex items-center space-x-3">
              <div className="hidden sm:flex flex-col items-end">
                <span className="text-sm font-medium text-slate-200">{username?.split('@')[0] || 'Student'}</span>
                <span className="text-xs text-slate-500">Active</span>
              </div>
              <div className="w-10 h-10 rounded-full bg-slate-800 border-2 border-primary/30 flex items-center justify-center text-primary font-bold shadow-inner">
                {username?.charAt(0).toUpperCase() || 'S'}
              </div>
            </div>
          </div>
        </header>

        {/* Page Content */}
        <div className="flex-1 overflow-auto p-4 md:p-8 relative">
          <Outlet />
        </div>
      </main>
    </div>
  );
};

export default Layout;
