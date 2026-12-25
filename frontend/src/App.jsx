import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from './context/AuthContext.jsx';
import Layout from './components/Layout.jsx';
import AuthPage from './pages/AuthPage.jsx';
import MyReports from './pages/MyReports.jsx';
import NewReport from './pages/NewReport.jsx';
import ReportDetail from './pages/ReportDetail.jsx';
import Dashboard from './pages/Dashboard.jsx';

const homeFor = (user) => (user.role === 'ROLE_CITIZEN' ? '/reports' : '/dashboard');

function Protected({ roles, children }) {
  const { user, loading } = useAuth();
  if (loading) return <p className="p-8 text-steel">Loading…</p>;
  if (!user) return <Navigate to="/login" replace />;
  if (roles && !roles.includes(user.role)) return <Navigate to={homeFor(user)} replace />;
  return children;
}

function GuestOnly({ children }) {
  const { user, loading } = useAuth();
  if (loading) return null;
  return user ? <Navigate to={homeFor(user)} replace /> : children;
}

function HomeRedirect() {
  const { user, loading } = useAuth();
  if (loading) return <p className="p-8 text-steel">Loading…</p>;
  return <Navigate to={user ? homeFor(user) : '/login'} replace />;
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<GuestOnly><AuthPage mode="login" /></GuestOnly>} />
      <Route path="/register" element={<GuestOnly><AuthPage mode="register" /></GuestOnly>} />
      <Route element={<Protected><Layout /></Protected>}>
        <Route path="/reports" element={<Protected roles={['ROLE_CITIZEN']}><MyReports /></Protected>} />
        <Route path="/reports/new" element={<Protected roles={['ROLE_CITIZEN']}><NewReport /></Protected>} />
        <Route path="/reports/:id" element={<ReportDetail />} />
        <Route path="/dashboard" element={<Protected roles={['ROLE_ADMIN']}><Dashboard /></Protected>} />
      </Route>
      <Route path="*" element={<HomeRedirect />} />
    </Routes>
  );
}
