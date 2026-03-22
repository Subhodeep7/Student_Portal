import React, { useEffect, useState } from 'react';
import { getMarks } from '../../services/api';

interface MarksSubject {
  courseCode: string;
  courseTitle: string;
  category: string;
  credits: number;
  internalMarks: { obtained: number; total: number };
  externalMarks: { obtained: number; total: number };
  totalMarks: number;
  grade: string;
  gradePoint: number;
}

const MarksPage: React.FC = () => {
  const [loading, setLoading] = useState(true);
  const [cgpa, setCGPA] = useState(0);
  const [sgpa, setSGPA] = useState(0);
  const [totalCredits, setTotalCredits] = useState(0);
  const [marks, setMarks] = useState<MarksSubject[]>([]);

  useEffect(() => {
    const fetchMarks = async () => {
      try {
        const response = await getMarks();
        setCGPA(response.data.cumulativeGPA);
        setSGPA(response.data.semesterGPA);
        setTotalCredits(response.data.totalCredits);
        setMarks(response.data.marksData || []);
      } catch (error) {
        console.error('Failed to fetch marks', error);
      } finally {
        setLoading(false);
      }
    };

    fetchMarks();
  }, []);

  if (loading) return <div className="text-slate-400 p-8 text-center h-full flex items-center justify-center">Loading grades metrics...</div>;

  const getGradeColor = (grade: string) => {
    if (!grade) return 'text-slate-400';
    if (grade.includes('+') || grade === 'O') return 'text-green-400';
    if (grade === 'B' || grade === 'C') return 'text-yellow-400';
    return 'text-red-400';
  };

  return (
    <div className="p-6 space-y-8 max-w-7xl mx-auto">
      {/* GPA Cards */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div className="bg-slate-800 border-t-4 border-cyan-500 rounded-lg p-8 text-center shadow-lg hover:bg-slate-700/50 transition-colors">
          <div className="text-4xl font-bold text-cyan-400 tracking-wide">{cgpa.toFixed(2)}</div>
          <div className="text-slate-400 text-xs font-bold uppercase tracking-widest mt-3">Cumulative GPA</div>
        </div>
        <div className="bg-slate-800 border-t-4 border-emerald-500 rounded-lg p-8 text-center shadow-lg hover:bg-slate-700/50 transition-colors">
          <div className="text-4xl font-bold text-emerald-400 tracking-wide">{sgpa.toFixed(2)}</div>
          <div className="text-slate-400 text-xs font-bold uppercase tracking-widest mt-3">Semester SGPA</div>
        </div>
        <div className="bg-slate-800 border-t-4 border-fuchsia-500 rounded-lg p-8 text-center shadow-lg hover:bg-slate-700/50 transition-colors">
          <div className="text-4xl font-bold text-fuchsia-400 tracking-wide">{totalCredits}</div>
          <div className="text-slate-400 text-xs font-bold uppercase tracking-widest mt-3">Total Credits</div>
        </div>
      </div>

      {/* Marks Table */}
      <div className="bg-slate-800 border border-slate-700 rounded-lg overflow-hidden shadow-xl">
        <div className="p-4 bg-slate-900 border-b border-slate-700 flex items-center justify-between">
          <h2 className="text-lg font-bold text-white uppercase tracking-wider">Course-wise Marks</h2>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="bg-[#0f172a]">
              <tr className="border-b border-slate-700 text-xs uppercase tracking-wider text-slate-400 font-bold">
                <th className="px-6 py-4 text-left font-bold">Course Code</th>
                <th className="px-6 py-4 text-left font-bold">Course Title</th>
                <th className="px-4 py-4 text-center font-bold">Category</th>
                <th className="px-4 py-4 text-center font-bold">Credits</th>
                <th className="px-4 py-4 text-center font-bold text-cyan-500">Internal</th>
                <th className="px-4 py-4 text-center font-bold text-cyan-500">External</th>
                <th className="px-4 py-4 text-center font-bold text-emerald-500">Total</th>
                <th className="px-6 py-4 text-right font-bold">Grade</th>
                <th className="px-6 py-4 text-right font-bold w-24">Points</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-700/50">
              {marks.map((subject) => (
                <tr key={subject.courseCode} className="hover:bg-slate-700/40 transition-colors">
                  <td className="px-6 py-4 font-mono font-bold text-cyan-400/90">{subject.courseCode}</td>
                  <td className="px-6 py-4 text-white font-medium">{subject.courseTitle}</td>
                  <td className="px-4 py-4 text-center text-slate-400 text-xs">{subject.category}</td>
                  <td className="px-4 py-4 text-center font-bold text-slate-300">{subject.credits}</td>
                  
                  {/* Internal nested layout */}
                  <td className="px-4 py-4 text-center whitespace-nowrap">
                    <span className="font-bold text-slate-200">{subject.internalMarks?.obtained || 0}</span>
                    <span className="text-slate-500 mx-1">/</span>
                    <span className="text-slate-500 text-xs">{subject.internalMarks?.total || 0}</span>
                  </td>
                  
                  {/* External nested layout */}
                  <td className="px-4 py-4 text-center whitespace-nowrap">
                    <span className="font-bold text-slate-200">{subject.externalMarks?.obtained || 0}</span>
                    <span className="text-slate-500 mx-1">/</span>
                    <span className="text-slate-500 text-xs">{subject.externalMarks?.total || 0}</span>
                  </td>
                  
                  <td className="px-4 py-4 text-center font-bold text-emerald-400 text-lg">{subject.totalMarks}</td>
                  
                  <td className="px-6 py-4 text-right">
                    <span className={`inline-flex items-center justify-center px-3 py-1 rounded bg-slate-900 border border-slate-700 font-bold text-lg shadow-inner ${getGradeColor(subject.grade)}`}>
                        {subject.grade || '-'}
                    </span>
                  </td>
                  <td className="px-6 py-4 text-right font-bold text-white text-lg">
                    {subject.gradePoint ? subject.gradePoint.toFixed(1) : '-'}
                  </td>
                </tr>
              ))}
              {marks.length === 0 && (
                 <tr>
                    <td colSpan={9} className="px-6 py-8 text-center text-slate-500 font-medium text-lg border-t border-slate-700">No marks documented or portal structure mismatch.</td>
                 </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
};

export default MarksPage;
