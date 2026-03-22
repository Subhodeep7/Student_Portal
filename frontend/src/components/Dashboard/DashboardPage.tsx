import React, { useEffect, useState } from 'react';
import { motion } from 'framer-motion';
import { Activity, BookOpen, Clock, AlertCircle, Loader2 } from 'lucide-react';
import { useStudentData } from '../../context/AuthContext';
import { getStudentProfile, getAttendance, getMarks, getTimetableToday, getNotifications } from '../../services/api';

const DashboardPage: React.FC = () => {
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  
  const { 
    studentData, setStudentData,
    attendanceData, setAttendanceData,
    marksData, setMarksData,
    timetableData, setTimetableData
  } = useStudentData();

  const [notifications, setNotifications] = useState<any[]>([]);

  useEffect(() => {
    const fetchDashboardData = async () => {
      setLoading(true);
      setError('');
      try {
        const [profile, attendance, marks, timetable, notifs] = await Promise.all([
          getStudentProfile(),
          getAttendance(),
          getMarks(),
          getTimetableToday(),
          getNotifications(),
        ]);
        
        setStudentData(profile.data);
        setAttendanceData(attendance.data);
        setMarksData(marks.data);
        setTimetableData(timetable.data);
        setNotifications(notifs.data);
      } catch (err) {
        console.error('Failed to fetch dashboard data', err);
        setError('Failed to load dashboard data. Please try again.');
      } finally {
        setLoading(false);
      }
    };
    
    fetchDashboardData();
  }, [setStudentData, setAttendanceData, setMarksData, setTimetableData]);

  if (loading) {
    return (
      <div className="h-full flex items-center justify-center">
        <Loader2 className="w-10 h-10 text-primary animate-spin" />
      </div>
    );
  }

  if (error) {
    return (
      <div className="glass-panel p-6 rounded-2xl text-center">
        <AlertCircle className="w-12 h-12 text-error mx-auto mb-4" />
        <h2 className="text-xl font-bold text-white mb-2">Error Loading Dashboard</h2>
        <p className="text-slate-400">{error}</p>
        <button 
          onClick={() => window.location.reload()}
          className="mt-6 px-6 py-2 bg-primary text-white rounded-lg hover:bg-primary-focus transition-colors"
        >
          Retry
        </button>
      </div>
    );
  }

  const attendancePercent = attendanceData?.overallAttendancePercent || 0;
  const classesToday = timetableData?.classes?.length || 0;
  const pendingTasks = notifications?.filter(n => !n.read).length || 0;

  const stats = [
    { title: 'Current CGPA', value: marksData?.cgpa?.toFixed(2) || 'N/A', icon: Activity, color: 'text-primary' },
    { title: 'Attendance', value: `${attendancePercent}%`, icon: Clock, color: attendancePercent > 75 ? 'text-success' : 'text-error' },
    { title: 'Classes Today', value: classesToday.toString(), icon: BookOpen, color: 'text-secondary' },
    { title: 'Pending Tasks', value: pendingTasks.toString(), icon: AlertCircle, color: 'text-warning' },
  ];

  return (
    <div className="space-y-6">
      <motion.div
        initial={{ opacity: 0, y: 15 }}
        animate={{ opacity: 1, y: 0 }}
        className="glass-panel p-6 rounded-2xl bg-gradient-to-br from-slate-900/80 to-slate-800/80"
      >
        <h1 className="text-2xl font-bold text-white mb-2">
          Welcome back, <span className="text-gradient">{studentData?.name?.split(' ')[0] || 'Student'}</span>!
        </h1>
        <p className="text-slate-400">Here's your academic overview for Semester {studentData?.semester || '-'}.</p>
      </motion.div>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        {stats.map((stat, idx) => {
          const Icon = stat.icon;
          return (
            <motion.div
              key={stat.title}
              initial={{ opacity: 0, y: 20 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: idx * 0.1 }}
              className="glass-card p-6 rounded-2xl hover:bg-white/10 transition-colors"
            >
              <div className="flex items-center justify-between mb-4">
                <div className={`w-12 h-12 rounded-xl bg-slate-900/50 flex items-center justify-center ${stat.color} shadow-inner`}>
                  <Icon className="w-6 h-6" />
                </div>
              </div>
              <h3 className="text-3xl font-bold text-white mb-1">{stat.value}</h3>
              <p className="text-sm text-slate-400 font-medium">{stat.title}</p>
            </motion.div>
          );
        })}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <motion.div
          initial={{ opacity: 0, scale: 0.95 }}
          animate={{ opacity: 1, scale: 1 }}
          transition={{ delay: 0.4 }}
          className="col-span-2 glass-panel p-6 rounded-2xl min-h-[300px]"
        >
          <h2 className="text-xl font-bold text-white mb-4">Weekly Attendance Trend</h2>
          <div className="w-full h-full flex flex-col items-center justify-center text-slate-500">
            {/* Will integrate Recharts here later */}
            <Activity className="w-12 h-12 mb-3 text-slate-700" />
            <p className="text-sm">Charting modules will be injected shortly...</p>
          </div>
        </motion.div>

        <motion.div
          initial={{ opacity: 0, scale: 0.95 }}
          animate={{ opacity: 1, scale: 1 }}
          transition={{ delay: 0.5 }}
          className="col-span-1 glass-card p-6 rounded-2xl"
        >
          <h2 className="text-xl font-bold text-white mb-4">Upcoming Deadlines</h2>
          {notifications && notifications.length > 0 ? (
            <ul className="space-y-4">
              {notifications.slice(0, 4).map((notif: any) => (
                <li key={notif.id} className="flex items-start space-x-3 p-3 rounded-xl bg-slate-800/50">
                  <div className={`w-2 h-2 mt-2 rounded-full ${notif.type === 'CLASS_REMINDER' ? 'bg-primary' : 'bg-warning'}`} />
                  <div>
                    <p className="text-white font-medium text-sm">{notif.title}</p>
                    <p className="text-xs text-slate-400 mt-1">{notif.message}</p>
                  </div>
                </li>
              ))}
            </ul>
          ) : (
            <div className="h-32 flex items-center justify-center">
              <p className="text-slate-500 text-sm">No impending deadlines!</p>
            </div>
          )}
        </motion.div>
      </div>
    </div>
  );
};

export default DashboardPage;
