import { useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export function AuthHandoffPage() {
  const { setTokensAndLoad, user } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    const hash = window.location.hash.replace(/^#/, '');
    const params = new URLSearchParams(hash);
    const accessToken = params.get('accessToken');
    const refreshToken = params.get('refreshToken') || '';

    if (accessToken) {
      window.history.replaceState(null, '', '/auth-handoff');
      setTokensAndLoad(accessToken, refreshToken).catch(() => navigate('/login'));
    } else {
      navigate('/login');
    }
  }, [setTokensAndLoad, navigate]);

  useEffect(() => {
    if (user) {
      if (user.role === 'SUPER_ADMIN') {
        navigate('/admin', { replace: true });
      } else {
        navigate('/dashboard', { replace: true });
      }
    }
  }, [user, navigate]);

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-50 text-sm text-slate-600">
      Signing you in to Den Mentor...
    </div>
  );
}
