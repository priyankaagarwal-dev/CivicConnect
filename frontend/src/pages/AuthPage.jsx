import { useEffect, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';
import AuthShell, {
  ArrowIcon,
  EyeIcon,
  EyeOffIcon,
  LockIcon,
  MailIcon,
  UserIcon,
  inputClass,
  leadIconClass,
  primaryButtonClass,
} from '../components/AuthShell.jsx';

const REMEMBER_KEY = 'cc_remembered_email';

const readSavedEmail = () => {
  try {
    return localStorage.getItem(REMEMBER_KEY) || '';
  } catch {
    return '';
  }
};

const writeSavedEmail = (email) => {
  try {
    if (email) localStorage.setItem(REMEMBER_KEY, email);
    else localStorage.removeItem(REMEMBER_KEY);
  } catch {
    // Ignore storage errors in restricted contexts.
  }
};

export default function AuthPage({ mode }) {
  const isRegister = mode === 'register';
  const { login, register } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const notice = location.state?.notice || '';

  const [saved] = useState(readSavedEmail);
  const [form, setForm] = useState({
    name: '',
    email: isRegister ? '' : saved,
    password: '',
  });
  const [remember, setRemember] = useState(Boolean(saved));
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    setError('');
    if (!isRegister && !form.email && saved) {
      setForm((prev) => ({ ...prev, email: saved }));
    }
  }, [isRegister]); // eslint-disable-line react-hooks/exhaustive-deps

  const updateField = (key) => (e) => setForm((prev) => ({ ...prev, [key]: e.target.value }));

  function switchMode(nextMode) {
    if (nextMode === mode) return;
    setError('');
    navigate(nextMode === 'register' ? '/register' : '/login', { replace: true });
  }

  async function submit(e) {
    e.preventDefault();
    setError('');

    if (isRegister && form.name.trim().length < 2) {
      setError('Enter your name (at least 2 characters).');
      return;
    }
    if (!form.email.trim()) {
      setError('Enter your email address.');
      return;
    }
    if (isRegister && form.password.length < 8) {
      setError('Use a password with at least 8 characters.');
      return;
    }
    if (!form.password) {
      setError('Enter your password.');
      return;
    }

    setBusy(true);
    try {
      const user = isRegister
        ? await register({
            name: form.name.trim(),
            email: form.email.trim(),
            password: form.password,
          })
        : await login({
            email: form.email.trim(),
            password: form.password,
          });
      if (!isRegister) writeSavedEmail(remember ? form.email.trim() : '');
      navigate(user.role === 'ROLE_CITIZEN' ? '/reports' : '/dashboard', { replace: true });
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthShell>
      <div
        role="tablist"
        aria-label="Authentication mode"
        className="grid grid-cols-2 rounded-xl bg-slate-100 p-1"
      >
        <button
          type="button"
          role="tab"
          aria-selected={!isRegister}
          onClick={() => switchMode('login')}
          className={`rounded-lg py-2.5 text-sm font-bold transition ${
            !isRegister ? 'bg-white text-blue-700 shadow-sm' : 'text-slate-600 hover:text-slate-900'
          }`}
        >
          Login
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={isRegister}
          onClick={() => switchMode('register')}
          className={`rounded-lg py-2.5 text-sm font-bold transition ${
            isRegister ? 'bg-white text-blue-700 shadow-sm' : 'text-slate-600 hover:text-slate-900'
          }`}
        >
          Create account
        </button>
      </div>

      <form onSubmit={submit} className="mt-6" noValidate>
        <h2 className="text-2xl font-extrabold tracking-tight text-slate-900 sm:text-3xl">
          {isRegister ? 'Create your account' : 'Welcome back'}
        </h2>
        <p className="mt-1 text-sm text-slate-600">
          {isRegister
            ? 'Sign up as a citizen to report and track local issues.'
            : 'Sign in to check your reports or open the admin queue.'}
        </p>

        {notice && !isRegister && (
          <p role="status" className="mt-4 rounded-lg bg-green-50 px-3 py-2.5 text-sm font-medium text-green-800">
            {notice}
          </p>
        )}

        <div className="mt-5 space-y-3.5">
          {isRegister && (
            <div className="relative">
              <label htmlFor="name" className="sr-only">Full name</label>
              <UserIcon className={leadIconClass} />
              <input
                id="name"
                className={inputClass}
                placeholder="Full name"
                value={form.name}
                onChange={updateField('name')}
                autoComplete="name"
                required
              />
            </div>
          )}

          <div className="relative">
            <label htmlFor="email" className="sr-only">Email address</label>
            <MailIcon className={leadIconClass} />
            <input
              id="email"
              type="email"
              className={inputClass}
              placeholder="Email address"
              value={form.email}
              onChange={updateField('email')}
              autoComplete="email"
              required
            />
          </div>

          <div className="relative">
            <label htmlFor="password" className="sr-only">Password</label>
            <LockIcon className={leadIconClass} />
            <input
              id="password"
              type={showPassword ? 'text' : 'password'}
              className={`${inputClass} pr-12`}
              placeholder="Password"
              value={form.password}
              onChange={updateField('password')}
              autoComplete={isRegister ? 'new-password' : 'current-password'}
              required
            />
            <button
              type="button"
              onClick={() => setShowPassword((v) => !v)}
              aria-label={showPassword ? 'Hide password' : 'Show password'}
              className="absolute right-3 top-1/2 -translate-y-1/2 rounded p-1 text-slate-500 hover:text-blue-700"
            >
              {showPassword ? <EyeOffIcon /> : <EyeIcon />}
            </button>
          </div>
          {isRegister && <p className="-mt-1 text-xs text-slate-500">Use at least 8 characters.</p>}
        </div>

        {!isRegister && (
          <div className="mt-4 flex items-center justify-between text-sm">
            <label className="flex cursor-pointer items-center gap-2 text-slate-700">
              <input
                type="checkbox"
                checked={remember}
                onChange={(e) => setRemember(e.target.checked)}
                className="h-4 w-4 rounded border-slate-300 accent-blue-600"
              />
              Remember email
            </label>
          </div>
        )}

        {error && (
          <p role="alert" className="mt-4 rounded-lg bg-red-50 px-3 py-2.5 text-sm font-medium text-red-700">
            {error}
          </p>
        )}

        <button disabled={busy} className={primaryButtonClass}>
          {busy ? 'Please wait…' : isRegister ? 'Create citizen account' : 'Login'}
          {!busy && <ArrowIcon className="h-4 w-4" />}
        </button>
      </form>
    </AuthShell>
  );
}
