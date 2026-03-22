import axios from 'axios';

const api = axios.create({
  baseURL: 'http://localhost:8080/api',
  headers: {
    'Content-Type': 'application/json',
  },
});

// Add a request interceptor to attach JWT token
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('accessToken');
    if (token && config.headers) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Optional: Add a response interceptor to refresh tokens or logout on 401
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      // Handle unauthorized (clear tokens, redirect to login, etc.)
      localStorage.removeItem('accessToken');
      localStorage.removeItem('username');
      window.dispatchEvent(new Event('auth-unauthorized'));
    }
    return Promise.reject(error);
  }
);

export const getStudentProfile = () => api.get('/student/profile');
export const getAttendance = () => api.get('/attendance/analytics');
export const getMarks = () => api.get('/marks/grades');
export const getTimetableToday = () => api.get('/timetable/today');
export const getTimetableWeek = () => api.get('/timetable/week');
export const getExams = () => api.get('/exams/upcoming');
export const getAssignments = () => api.get('/assignments/pending');
export const getNotifications = () => api.get('/notifications');
export const markNotificationRead = (id: string) => api.post(`/notifications/${id}/mark-read`);
export const deleteNotification = (id: string) => api.delete(`/notifications/${id}`);

export default api;
