import React, { createContext, useState, useEffect, useContext } from 'react';

interface AuthContextType {
  isAuthenticated: boolean;
  username: string | null;
  studentData: any;
  attendanceData: any;
  marksData: any;
  timetableData: any;
  setStudentData: (data: any) => void;
  setAttendanceData: (data: any) => void;
  setMarksData: (data: any) => void;
  setTimetableData: (data: any) => void;
  login: (token: string, user: string) => void;
  logout: () => void;
}

export const AuthContext = createContext<AuthContextType>({
  isAuthenticated: false,
  username: null,
  studentData: null,
  attendanceData: null,
  marksData: null,
  timetableData: null,
  setStudentData: () => {},
  setAttendanceData: () => {},
  setMarksData: () => {},
  setTimetableData: () => {},
  login: () => {},
  logout: () => {},
});

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [isAuthenticated, setIsAuthenticated] = useState<boolean>(false);
  const [username, setUsername] = useState<string | null>(null);
  
  const [studentData, setStudentData] = useState<any>(null);
  const [attendanceData, setAttendanceData] = useState<any>(null);
  const [marksData, setMarksData] = useState<any>(null);
  const [timetableData, setTimetableData] = useState<any>(null);

  useEffect(() => {
    const token = localStorage.getItem('accessToken');
    const storedUser = localStorage.getItem('username');
    if (token) {
      setIsAuthenticated(true);
      setUsername(storedUser);
    }

    const handleUnauthorized = () => {
      setIsAuthenticated(false);
      setUsername(null);
      setStudentData(null);
      setAttendanceData(null);
      setMarksData(null);
      setTimetableData(null);
    };

    window.addEventListener('auth-unauthorized', handleUnauthorized);
    return () => window.removeEventListener('auth-unauthorized', handleUnauthorized);
  }, []);

  const login = (token: string, user: string) => {
    localStorage.setItem('accessToken', token);
    localStorage.setItem('username', user);
    setIsAuthenticated(true);
    setUsername(user);
  };

  const logout = () => {
    localStorage.removeItem('accessToken');
    localStorage.removeItem('username');
    setIsAuthenticated(false);
    setUsername(null);
    setStudentData(null);
    setAttendanceData(null);
    setMarksData(null);
    setTimetableData(null);
  };

  return (
    <AuthContext.Provider value={{
      isAuthenticated, username, login, logout,
      studentData, setStudentData,
      attendanceData, setAttendanceData,
      marksData, setMarksData,
      timetableData, setTimetableData
    }}>
      {children}
    </AuthContext.Provider>
  );
};

export const useStudentData = () => useContext(AuthContext);
