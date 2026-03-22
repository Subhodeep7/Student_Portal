import React, { useEffect, useState } from 'react';
import { motion } from 'framer-motion';
import { Calendar as CalendarIcon, Clock, MapPin, Loader2, AlertCircle } from 'lucide-react';
import { getTimetableWeek } from '../../services/api';

const DAYS = ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday'];
// Typical university day from 8 AM to 5 PM
const HOURS = Array.from({ length: 10 }, (_, i) => i + 8); 

const TimetablePage: React.FC = () => {
  const [classes, setClasses] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const fetchTimetable = async () => {
      try {
        const response = await getTimetableWeek();
        setClasses(response.data.classes || []);
      } catch (err) {
        console.error('Failed to load timetable:', err);
        setError('Failed to fetch the timetable data.');
      } finally {
        setLoading(false);
      }
    };
    fetchTimetable();
  }, []);

  if (loading) {
    return (
      <div className="flex h-full items-center justify-center p-8">
        <Loader2 className="w-10 h-10 text-primary animate-spin" />
      </div>
    );
  }

  if (error) {
    return (
      <div className="flex h-full items-center justify-center p-8 text-error text-center">
        <div>
          <AlertCircle className="w-12 h-12 mx-auto mb-4" />
          <p>{error}</p>
        </div>
      </div>
    );
  }

  // Helper to place classes in a CSS Grid (1 col per day, 10 rows per hour)
  // Assuming 1 period = 1 hour for display purposes, starting from 8 AM as row 1.
  const getGridPosition = (cls: any) => {
    const dayIndex = DAYS.indexOf(cls.day) + 1; // +1 because css grid is 1-indexed, and we have a time col
    if (dayIndex < 1) return { display: 'none' };
    
    // For simplicity, we map period 1-> 8 AM, 2-> 9 AM, etc.
    const rowStart = cls.period + 1; // +1 to skip header row
    return {
      gridColumn: dayIndex + 1, // +1 for the time label column
      gridRow: `${rowStart} / span 1`
    };
  };

  const colors = ['bg-primary/20 border-primary/40', 'bg-secondary/20 border-secondary/40', 'bg-accent/20 border-accent/40', 'bg-success/20 border-success/40', 'bg-warning/20 border-warning/40'];

  return (
    <div className="space-y-6 h-full flex flex-col">
      <motion.div
        initial={{ opacity: 0, y: 15 }}
        animate={{ opacity: 1, y: 0 }}
        className="glass-panel p-6 rounded-2xl flex flex-col md:flex-row items-center justify-between"
      >
        <div>
          <h1 className="text-2xl font-bold text-white mb-2">Weekly Timetable</h1>
          <p className="text-slate-400">View your comprehensive class schedule.</p>
        </div>
        <div className="mt-4 md:mt-0 px-6 py-4 rounded-xl bg-slate-900/50 border border-slate-700/50 flex flex-col items-center">
          <CalendarIcon className="w-6 h-6 text-primary mb-1" />
          <span className="text-sm font-semibold text-slate-300">Mon - Fri</span>
        </div>
      </motion.div>

      <motion.div
        initial={{ opacity: 0, scale: 0.98 }}
        animate={{ opacity: 1, scale: 1 }}
        transition={{ delay: 0.1 }}
        className="glass-panel rounded-2xl flex-1 min-h-[600px] overflow-auto hide-scrollbar relative"
      >
        <div className="min-w-[800px] pb-6">
          {/* Grid Layout Engine */}
          <div 
            className="grid gap-2 p-6"
            style={{ 
              gridTemplateColumns: `60px repeat(${DAYS.length}, 1fr)`,
              gridTemplateRows: `auto repeat(${HOURS.length}, minmax(80px, 1fr))`
            }}
          >
            {/* Corner Cell */}
            <div className="sticky top-0 z-10 bg-[var(--color-base-100)]/80 backdrop-blur-sm" />

            {/* Day Headers */}
            {DAYS.map((day, idx) => (
              <div 
                key={day} 
                className="sticky top-0 z-10 text-center py-3 font-bold text-sm text-slate-200 uppercase tracking-wider bg-[var(--color-base-100)]/90 backdrop-blur-md rounded-xl border border-slate-700/50 shadow-sm"
                style={{ gridColumn: idx + 2, gridRow: 1 }}
              >
                {day}
              </div>
            ))}

            {/* Time Scales */}
            {HOURS.map((hour, idx) => (
              <div 
                key={hour} 
                className="text-right pr-4 py-2 text-xs font-semibold text-slate-500 border-t border-slate-800/30 relative -top-3"
                style={{ gridColumn: 1, gridRow: idx + 2 }}
              >
                {hour > 12 ? `${hour - 12} PM` : `${hour} AM`}
              </div>
            ))}

            {/* Background Grid Lines */}
            {HOURS.map((_, rIdx) => (
              DAYS.map((__, cIdx) => (
                <div 
                  key={`bg-${rIdx}-${cIdx}`} 
                  className="border-t border-slate-800/30 w-full h-full"
                  style={{ gridColumn: cIdx + 2, gridRow: rIdx + 2 }}
                />
              ))
            ))}

            {/* Class Blocks */}
            {classes.map((cls, idx) => {
              const colorClass = colors[hashString(cls.subjectCode) % colors.length];
              
              return (
                <motion.div
                  key={`${cls.day}-${cls.period}-${idx}`}
                  initial={{ opacity: 0, scale: 0.8 }}
                  animate={{ opacity: 1, scale: 1 }}
                  transition={{ delay: 0.1 + (idx * 0.05) }}
                  className={`relative p-3 rounded-xl border ${colorClass} hover:brightness-110 transition-all cursor-pointer group hover:z-20 hover:scale-[1.02] shadow-sm`}
                  style={getGridPosition(cls)}
                >
                  <p className="text-xs font-bold text-white leading-tight mb-1 line-clamp-2">{cls.subjectName}</p>
                  <p className="text-[10px] text-slate-300 font-medium">{cls.subjectCode}</p>
                  
                  <div className="mt-2 space-y-1">
                    <div className="flex items-center text-[10px] text-slate-400">
                      <Clock className="w-3 h-3 mr-1" />
                      {cls.startTime} - {cls.endTime}
                    </div>
                    <div className="flex items-center text-[10px] text-slate-400">
                      <MapPin className="w-3 h-3 mr-1" />
                      {cls.room || 'TBA'}
                    </div>
                  </div>
                  
                  {/* Tooltip Expansion */}
                  <div className="absolute hidden group-hover:block top-full left-0 z-30 mt-2 w-48 bg-slate-800 text-slate-200 text-xs rounded-lg p-3 shadow-xl border border-slate-700">
                    <p className="font-bold text-white text-sm mb-1">{cls.subjectName}</p>
                    <p className="mt-1"><span className="text-slate-400">Instructor:</span> {cls.instructor || 'Unknown'}</p>
                    <p className="mt-1"><span className="text-slate-400">Room:</span> {cls.room || 'TBA'}</p>
                    <p className="mt-1"><span className="text-slate-400">Time:</span> {cls.startTime} to {cls.endTime}</p>
                  </div>
                </motion.div>
              );
            })}
          </div>
        </div>
      </motion.div>
    </div>
  );
};

// Simple hash generator to consistently colorize subjects
function hashString(str: string) {
  let hash = 0;
  for (let i = 0; i < str.length; i++) {
    hash = str.charCodeAt(i) + ((hash << 5) - hash);
  }
  return Math.abs(hash);
}

export default TimetablePage;
