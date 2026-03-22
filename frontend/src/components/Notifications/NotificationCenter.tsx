import React, { useState } from 'react';
import { Bell, Trash2, CheckCircle, AlertCircle, Calendar, GraduationCap } from 'lucide-react';
import { motion, AnimatePresence } from 'framer-motion';
import { useNotifications } from '../../hooks/useNotifications';

const NotificationCenter: React.FC = () => {
  const [isOpen, setIsOpen] = useState(false);
  const { notifications, unreadCount, markAsRead, deleteNotif } = useNotifications();

  const getIcon = (type: string) => {
    switch (type) {
      case 'ATTENDANCE_UPDATED': return <CheckCircle className="w-5 h-5 text-success" />;
      case 'LOW_ATTENDANCE': return <AlertCircle className="w-5 h-5 text-error" />;
      case 'MARKS_RELEASED': return <GraduationCap className="w-5 h-5 text-primary" />;
      case 'ASSIGNMENT_DUE': return <Calendar className="w-5 h-5 text-warning" />;
      case 'CLASS_REMINDER': return <Bell className="w-5 h-5 text-accent" />;
      default: return <Bell className="w-5 h-5 text-slate-400" />;
    }
  };

  return (
    <div className="relative">
      <button 
        onClick={() => setIsOpen(!isOpen)}
        className="relative p-2 rounded-full hover:bg-slate-800 transition-colors"
      >
        <Bell className="w-6 h-6 text-slate-300" />
        {unreadCount > 0 && (
          <span className="absolute top-0 right-0 w-5 h-5 bg-error text-white text-xs font-bold rounded-full flex items-center justify-center border-2 border-[var(--color-base-100)] animate-pulse">
            {unreadCount}
          </span>
        )}
      </button>

      <AnimatePresence>
        {isOpen && (
          <motion.div
            initial={{ opacity: 0, y: 10, scale: 0.95 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 10, scale: 0.95 }}
            className="absolute right-0 mt-3 w-80 md:w-96 glass-panel rounded-2xl shadow-2xl overflow-hidden z-50 border border-slate-700/50"
          >
            <div className="p-4 border-b border-slate-700/50 flex justify-between items-center bg-slate-900/50">
              <h3 className="font-bold text-white text-lg">Notifications</h3>
              <span className="text-xs font-medium bg-primary/20 text-primary px-2 py-1 rounded-md">
                {unreadCount} New
              </span>
            </div>

            <div className="max-h-96 overflow-y-auto hidden-scrollbar">
              {notifications.length === 0 ? (
                <div className="p-8 text-center text-slate-500">
                  <Bell className="w-8 h-8 mx-auto mb-3 opacity-20" />
                  <p>You're all caught up!</p>
                </div>
              ) : (
                <div className="divide-y divide-slate-800/50">
                  {notifications.map((notif: any) => (
                    <div 
                      key={notif.id}
                      className={`p-4 hover:bg-slate-800/30 transition-colors flex items-start gap-4 ${!notif.read ? 'bg-primary/5' : ''}`}
                      onClick={() => !notif.read && markAsRead(notif.id)}
                    >
                      <div className="mt-1 flex-shrink-0">
                        {getIcon(notif.type)}
                      </div>
                      <div className="flex-1 min-w-0">
                        <p className={`text-sm ${!notif.read ? 'text-white font-semibold' : 'text-slate-300 font-medium'}`}>
                          {notif.title}
                        </p>
                        <p className="text-xs text-slate-400 mt-1 line-clamp-2">
                          {notif.message}
                        </p>
                        <p className="text-[10px] text-slate-500 mt-2 uppercase tracking-wider font-semibold">
                          {new Date(notif.timestamp).toLocaleString(undefined, {
                            month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit'
                          })}
                        </p>
                      </div>
                      <button 
                        onClick={(e) => { e.stopPropagation(); deleteNotif(notif.id); }}
                        className="p-1.5 text-slate-500 hover:text-error hover:bg-error/10 rounded-lg transition-colors"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
};

export default NotificationCenter;
