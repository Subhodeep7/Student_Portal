import React, { useEffect, useState } from 'react';
import { getAttendance } from '../../services/api';
import AttendancePredictor from './AttendancePredictor';

interface AttendanceSubject {
  courseCode: string;
  courseTitle: string;
  category: string;
  facultyName: string;
  slot: string;
  roomNo: string;
  hoursConducted: number;
  hoursAbsent: number;
  attendancePercentage: number;
}

interface TestResult {
  testName: string;
  totalMarks: number;
  obtainedMarks: number;
}

const AttendancePage: React.FC = () => {
  const [loading, setLoading] = useState(true);
  const [overallPercentage, setOverallPercentage] = useState(0);
  const [subjects, setSubjects] = useState<AttendanceSubject[]>([]);
  const [testPerformance, setTestPerformance] = useState<any[]>([]);

  useEffect(() => {
    const fetchAttendance = async () => {
      try {
        const response = await getAttendance();
        setOverallPercentage(response.data.overallPercentage || 0);
        setSubjects(response.data.attendanceBySubject || []);
        setTestPerformance(response.data.testPerformance || []);
      } catch (error) {
        console.error('Failed to fetch attendance', error);
      } finally {
        setLoading(false);
      }
    };

    fetchAttendance();
  }, []);

  if (loading) return <div className="text-slate-400 p-8 text-center h-full flex items-center justify-center">Loading attendance metrics...</div>;

  const getColorClass = (percentage: number) => {
    if (percentage >= 85) return 'text-green-400'; 
    if (percentage >= 75) return 'text-yellow-400';
    return 'text-red-400';
  };

  return (
    <div className="p-6 space-y-8 max-w-7xl mx-auto">
      {/* Overall Attendance Card */}
      <div className="bg-slate-800 border-l-4 border-cyan-500 rounded-lg p-8 flex items-center justify-between shadow-xl">
        <div>
          <h1 className="text-3xl font-bold text-white tracking-wide">My Attendance</h1>
          <p className="text-slate-400 mt-1">Live data fetched directly from SRM Academia.</p>
        </div>
        <div className="text-right">
          <div className={`text-6xl font-bold ${getColorClass(overallPercentage)}`}>{overallPercentage}%</div>
          <div className="text-slate-300 font-medium uppercase tracking-widest mt-2 text-sm">Overall Attendance</div>
        </div>
      </div>

      {/* Subject-wise Attendance Table */}
      <div className="bg-slate-800 border border-slate-700 rounded-lg overflow-hidden shadow-lg">
        <div className="p-4 bg-slate-900/80 border-b border-slate-700">
          <h2 className="text-lg font-bold text-white uppercase tracking-wider">Subject-wise Attendance</h2>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="bg-[#0f172a]">
              <tr className="border-b border-slate-700 text-xs uppercase tracking-wider text-slate-400 font-bold">
                <th className="px-6 py-4 text-left">Course Code</th>
                <th className="px-6 py-4 text-left">Course Title</th>
                <th className="px-6 py-4 text-left">Category</th>
                <th className="px-6 py-4 text-left">Faculty Name</th>
                <th className="px-4 py-4 text-center">Slot</th>
                <th className="px-4 py-4 text-center">Room No</th>
                <th className="px-4 py-4 text-center">Conducted</th>
                <th className="px-4 py-4 text-center">Absent</th>
                <th className="px-6 py-4 text-right">Attn %</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-700/50">
              {subjects.map((subject) => (
                <tr key={subject.courseCode} className="hover:bg-slate-700/30 transition-colors">
                  <td className="px-6 py-4 font-mono font-semibold text-cyan-400/90">{subject.courseCode}</td>
                  <td className="px-6 py-4 text-slate-200 font-medium">{subject.courseTitle}</td>
                  <td className="px-6 py-4 text-slate-400 text-xs">{subject.category}</td>
                  <td className="px-6 py-4 text-slate-300 whitespace-nowrap">{subject.facultyName}</td>
                  <td className="px-4 py-4 text-center text-slate-400 font-mono">{subject.slot}</td>
                  <td className="px-4 py-4 text-center text-slate-400">{subject.roomNo}</td>
                  <td className="px-4 py-4 text-center text-slate-300 font-bold">{subject.hoursConducted}</td>
                  <td className="px-4 py-4 text-center text-slate-300 font-bold">{subject.hoursAbsent}</td>
                  <td className={`px-6 py-4 text-right font-bold text-lg ${getColorClass(subject.attendancePercentage)}`}>
                    {subject.attendancePercentage.toFixed(2)}%
                  </td>
                </tr>
              ))}
              {subjects.length === 0 && (
                 <tr>
                    <td colSpan={9} className="px-6 py-8 text-center text-slate-500 font-medium text-lg border-t border-slate-700">No attendance records found or portal structure mismatch.</td>
                 </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-2 gap-8">
        {/* Test Performance Section */}
        <div className="bg-slate-800 border border-slate-700 rounded-lg p-6 shadow-lg h-full flex flex-col">
          <h2 className="text-lg font-bold text-white mb-6 uppercase tracking-wider">Test Performance</h2>
          <div className="space-y-4 flex-1 overflow-auto hide-scrollbar">
            {testPerformance.map((course: any) => (
              <div key={course.courseCode} className="bg-slate-900 border border-slate-700 rounded-xl p-5 shadow-sm">
                <div className="flex justify-between items-center mb-4 border-b border-slate-800 pb-3">
                  <div>
                    <div className="font-mono text-cyan-400 font-bold text-base">{course.courseCode}</div>
                  </div>
                  <div className="px-3 py-1 bg-slate-800 rounded-full text-slate-400 text-xs font-semibold tracking-wider">
                     {course.courseType}
                  </div>
                </div>
                <div className="grid grid-cols-2 gap-4">
                  {course.tests.map((test: TestResult) => (
                    <div key={test.testName} className="bg-slate-800/80 rounded-lg p-4 border border-slate-700 shadow-inner">
                      <div className="text-slate-400 text-xs font-bold uppercase tracking-wider mb-2">{test.testName}</div>
                      <div className="text-xl font-bold text-white tracking-wide">
                        <span className="text-cyan-400">{test.obtainedMarks.toFixed(2)}</span> <span className="text-slate-500 font-medium text-sm">/ {test.totalMarks.toFixed(2)}</span>
                      </div>
                    </div>
                  ))}
                  {(!course.tests || course.tests.length === 0) && (
                     <div className="col-span-2 text-slate-500 text-sm mt-2">No tests documented.</div>
                  )}
                </div>
              </div>
            ))}
            {testPerformance.length === 0 && (
                 <div className="flex-1 flex items-center justify-center text-slate-500 font-medium pb-8 border border-dashed border-slate-700 rounded-xl">
                   No test metrics available.
                 </div>
            )}
          </div>
        </div>

        {/* Predictor Component */}
        <div className="h-full">
           <AttendancePredictor currentAttendance={overallPercentage} />
        </div>
      </div>
    </div>
  );
};

export default AttendancePage;
