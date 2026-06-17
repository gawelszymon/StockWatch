import { useEffect, useState } from "react";
import { Navigate, Route, Routes } from "react-router-dom";
import { me } from "./api";
import AuthPage from "./pages/AuthPage";
import ChartPage from "./pages/ChartPage";
import DashboardPage from "./pages/DashboardPage";

function ProtectedRoute({ user, children }) {
  if (!user) {
    return <Navigate to="/auth" replace />;
  }
  return children;
}

export default function App() {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    me()
      .then((data) => setUser(data))
      .catch(() => setUser(null))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <div className="centered">Loading...</div>;

  return (
    <Routes>
      <Route path="/auth" element={user ? <Navigate to="/" replace /> : <AuthPage onAuth={setUser} />} />
      <Route
        path="/"
        element={
          <ProtectedRoute user={user}>
            <DashboardPage user={user} onLogout={() => setUser(null)} />
          </ProtectedRoute>
        }
      />
      <Route
        path="/chart/:symbol"
        element={
          <ProtectedRoute user={user}>
            <ChartPage />
          </ProtectedRoute>
        }
      />
      <Route path="*" element={<Navigate to={user ? "/" : "/auth"} replace />} />
    </Routes>
  );
}
