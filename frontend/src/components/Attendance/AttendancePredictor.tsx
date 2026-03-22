import React, { useState } from 'react';

interface AttendancePredictorProps {
  currentAttendance: number;
}

export const AttendancePredictor: React.FC<AttendancePredictorProps> = ({ currentAttendance }) => {
  const [classesToSkip, setClassesToSkip] = useState(1);
  const [totalClasses] = useState(24); // Placeholder - should come from data

  const predictAttendance = (action: 'LEAVE' | 'OD_ML') => {
    // Assuming: current attendance X%, attended Y out of 24
    const attended = Math.ceil((currentAttendance / 100) * totalClasses);

    if (action === 'LEAVE') {
      // Skip classes: attended stays same, total increases
      const newTotal = totalClasses + classesToSkip;
      const predicted = (attended / newTotal) * 100;
      return predicted;
    } else {
      // OD/ML: both increase equally
      const newTotal = totalClasses + classesToSkip;
      const newAttended = attended + classesToSkip;
      const predicted = (newAttended / newTotal) * 100;
      return predicted;
    }
  };

  const leaveResult = predictAttendance('LEAVE');
  const odmlResult = predictAttendance('OD_ML');

  const getColor = (percentage: number) => {
    if (percentage >= 85) return 'text-green-400';
    if (percentage >= 75) return 'text-yellow-400';
    return 'text-red-400';
  };

  return (
    <div className="bg-slate-800 border border-slate-700 rounded-lg p-6">
      <h2 className="text-xl font-semibold text-white mb-4">Attendance Predictor</h2>
      
      <div className="mb-6 p-4 bg-slate-900 rounded">
        <label className="block text-slate-300 text-sm mb-2">Classes to skip/OD:</label>
        <input
          type="number"
          min="1"
          max="10"
          value={classesToSkip}
          onChange={(e) => setClassesToSkip(parseInt(e.target.value))}
          className="w-full bg-slate-800 border border-slate-600 rounded px-3 py-2 text-white"
        />
      </div>

      <div className="grid grid-cols-2 gap-4">
        {/* Leave Option */}
        <div className="bg-slate-900 border border-red-500/30 rounded p-4 flex flex-col items-center">
          <div className="text-sm text-slate-400 mb-2 font-bold uppercase tracking-widest">If you BUNk</div>
          <div className={`text-4xl font-bold ${getColor(leaveResult)} mb-2`}>
            {leaveResult.toFixed(1)}%
          </div>
          <div className="text-sm font-semibold text-slate-500">
            {leaveResult < 75 ? '⚠️ Below 75%' : '✓ Acceptable'}
          </div>
        </div>

        {/* OD/ML Option */}
        <div className="bg-slate-900 border border-green-500/30 rounded p-4 flex flex-col items-center">
          <div className="text-sm text-slate-400 mb-2 font-bold uppercase tracking-widest">If you GET OD</div>
          <div className={`text-4xl font-bold ${getColor(odmlResult)} mb-2`}>
            {odmlResult.toFixed(1)}%
          </div>
          <div className="text-sm font-semibold text-slate-500">
            {odmlResult >= 85 ? '✓ Safe' : '⚠️ Keep Monitoring'}
          </div>
        </div>
      </div>
    </div>
  );
};

export default AttendancePredictor;
