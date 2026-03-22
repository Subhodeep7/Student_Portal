import React, { useEffect, useState } from 'react';
import { motion } from 'framer-motion';
import Calendar from 'react-calendar';
import 'react-calendar/dist/Calendar.css';
import { Calendar as CalendarIcon, Loader2, FileText, CheckCircle } from 'lucide-react';
import { getExams, getAssignments } from '../../services/api';

const CalendarPage: React.FC = () => {
  const [date, setDate] = useState<Date>(new Date());
  const [exams, setExams] = useState<any[]>([]);
  const [assignments, setAssignments] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchEvents = async () => {
      try {
        const [examsRes, assignRes] = await Promise.all([
          getExams(),
          getAssignments()
        ]);
        setExams(examsRes.data.exams || []);
        setAssignments(assignRes.data.assignments || []);
      } catch (err) {
        console.error('Failed to load events', err);
      } finally {
        setLoading(false);
      }
    };
    fetchEvents();
  }, []);

  // Format YYYY-MM-DD
  const formatDate = (date: Date) => {
    const d = new Date(date);
    let month = '' + (d.getMonth() + 1);
    let day = '' + d.getDate();
    const year = d.getFullYear();

    if (month.length < 2) month = '0' + month;
    if (day.length < 2) day = '0' + day;

    return [year, month, day].join('-');
  };

  const getEventsForDate = (date: Date) => {
    const dateStr = formatDate(date);
    const dayExams = exams.filter(e => e.date === dateStr);
    const dayAssignments = assignments.filter(a => a.dueDate === dateStr);
    return { dayExams, dayAssignments };
  };

  // Custom tile content to show dots
  const tileContent = ({ date, view }: { date: Date, view: string }) => {
    if (view === 'month') {
      const { dayExams, dayAssignments } = getEventsForDate(date);
      if (dayExams.length > 0 || dayAssignments.length > 0) {
        return (
// CalendarPage replaced imports and mapping
          <div className="flex justify-center flex-wrap gap-1 mt-1">
            {dayExams.map((_e, i) => <div key={`e-${i}`} className="w-1.5 h-1.5 rounded-full bg-error" />)}
            {dayAssignments.map((_a, i) => <div key={`a-${i}`} className="w-1.5 h-1.5 rounded-full bg-warning" />)}
          </div>
        );
      }
    }
    return null;
  };

  const { dayExams: selectedExams, dayAssignments: selectedAssignments } = getEventsForDate(date);

  return (
    <div className="space-y-6 h-full flex flex-col">
      <motion.div
        initial={{ opacity: 0, y: 15 }}
        animate={{ opacity: 1, y: 0 }}
        className="glass-panel p-6 rounded-2xl flex flex-col md:flex-row items-center justify-between"
      >
        <div>
          <h1 className="text-2xl font-bold text-white mb-2">Academic Calendar</h1>
          <p className="text-slate-400">Track upcoming exams and assignment deadlines.</p>
        </div>
        <div className="mt-4 md:mt-0 flex items-center gap-2">
          <span className="flex items-center text-xs text-slate-400"><div className="w-2 h-2 rounded-full bg-error mr-2" /> Exams</span>
          <span className="flex items-center text-xs text-slate-400 ml-4"><div className="w-2 h-2 rounded-full bg-warning mr-2" /> Assignments</span>
        </div>
      </motion.div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 flex-1">
        {/* React Calendar Container */}
        <motion.div
          initial={{ opacity: 0, scale: 0.95 }}
          animate={{ opacity: 1, scale: 1 }}
          transition={{ delay: 0.1 }}
          className="lg:col-span-2 glass-panel p-6 rounded-2xl flex flex-col"
        >
          {loading ? (
             <div className="flex-1 flex justify-center items-center">
               <Loader2 className="w-10 h-10 text-primary animate-spin" />
             </div>
          ) : (
            <div className="calendar-wrapper w-full flex-1">
              <style>{`
                .react-calendar {
                  width: 100%;
                  background: transparent;
                  border: none;
                  font-family: inherit;
                  color: #e2e8f0;
                }
                .react-calendar__navigation button {
                  color: #fff;
                  font-weight: bold;
                  font-size: 1.1rem;
                  border-radius: 8px;
                }
                .react-calendar__navigation button:hover {
                  background-color: rgba(255,255,255,0.1);
                }
                .react-calendar__month-view__days__day {
                  color: #cbd5e1;
                  padding: 1rem 0.5rem;
                  border-radius: 12px;
                }
                .react-calendar__month-view__days__day--neighboringMonth {
                  color: #475569;
                }
                .react-calendar__tile:hover {
                  background-color: rgba(14, 165, 233, 0.2);
                  border-radius: 12px;
                }
                .react-calendar__tile--now {
                  background-color: rgba(255, 255, 255, 0.05);
                  border-radius: 12px;
                }
                .react-calendar__tile--active {
                  background-color: #0ea5e9 !important;
                  color: white;
                  border-radius: 12px;
                  font-weight: bold;
                }
                .react-calendar__month-view__weekdays {
                  text-transform: uppercase;
                  font-weight: bold;
                  font-size: 0.75rem;
                  color: #94a3b8;
                  margin-bottom: 1rem;
                }
                .react-calendar__month-view__weekdays__weekday abbr {
                  text-decoration: none;
                }
              `}</style>
              <Calendar 
                onChange={(val) => setDate(val as Date)} 
                value={date} 
                tileContent={tileContent}
              />
            </div>
          )}
        </motion.div>

        {/* Selected Date Details Gadget */}
        <motion.div
          initial={{ opacity: 0, x: 20 }}
          animate={{ opacity: 1, x: 0 }}
          transition={{ delay: 0.2 }}
          className="lg:col-span-1 glass-card p-6 rounded-2xl flex flex-col"
        >
          <div className="flex items-center gap-3 mb-6">
            <CalendarIcon className="w-6 h-6 text-primary" />
            <h2 className="text-xl font-bold text-white">
              {date.toLocaleDateString(undefined, { weekday: 'short', month: 'long', day: 'numeric' })}
            </h2>
          </div>

          <div className="flex-1 overflow-auto hide-scrollbar space-y-6">
            {selectedExams.length === 0 && selectedAssignments.length === 0 ? (
               <div className="text-center mt-12 text-slate-500">
                 <p>No events scheduled for this day.</p>
               </div>
            ) : (
               <>
                 {selectedExams.length > 0 && (
                   <div>
                     <h3 className="text-xs font-bold text-error uppercase tracking-wider mb-3">Exams</h3>
                     <div className="space-y-3">
                       {selectedExams.map((exam, i) => (
                         <div key={i} className="bg-error/10 border border-error/20 p-4 rounded-xl">
                           <p className="font-bold text-white mb-1">{exam.subject}</p>
                           <p className="text-xs text-slate-300 flex items-center gap-2">
                             <span className="font-semibold text-error">{exam.time}</span> • {exam.location}
                           </p>
                         </div>
                       ))}
                     </div>
                   </div>
                 )}

                 {selectedAssignments.length > 0 && (
                   <div>
                     <h3 className="text-xs font-bold text-warning uppercase tracking-wider mb-3 mt-6">Assignments</h3>
                     <div className="space-y-3">
                       {selectedAssignments.map((assign, i) => (
                         <div key={i} className="bg-warning/10 border border-warning/20 p-4 rounded-xl flex items-start gap-3">
                           {assign.submitted ? (
                             <CheckCircle className="w-5 h-5 text-success shrink-0 mt-0.5" />
                           ) : (
                             <FileText className="w-5 h-5 text-warning shrink-0 mt-0.5" />
                           )}
                           <div>
                             <p className="font-bold text-white mb-1">{assign.title}</p>
                             <p className="text-xs text-slate-300">{assign.subject}</p>
                           </div>
                         </div>
                       ))}
                     </div>
                   </div>
                 )}
               </>
            )}
          </div>
        </motion.div>
      </div>
    </div>
  );
};

export default CalendarPage;
