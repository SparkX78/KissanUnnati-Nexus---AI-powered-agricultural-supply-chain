import { FormEvent, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowLeft, Eye, EyeOff, Leaf, LoaderCircle, LockKeyhole, Mail, MapPin, Phone, Sprout, UserRound } from 'lucide-react';
import { login, register, resendEmailVerification, saveSession, verifyEmail } from '@/lib/api-client';

type Role = 'FARMER' | 'OWNER' | 'PARTNER';

export default function LoginPage() {
  const navigate = useNavigate();
  const [mode, setMode] = useState<'login' | 'register' | 'verify'>('login');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState<Role>('FARMER');
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [phone, setPhone] = useState('');
  const [location, setLocation] = useState('');
  const [state, setState] = useState('');
  const [companyName, setCompanyName] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [busy, setBusy] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  const [otp, setOtp] = useState('');

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setError('');
    setSuccess('');
    setBusy(true);
    try {
      if (mode === 'register') {
        const result = await register({ email: email.trim(), password, phone, firstName: firstName.trim(), lastName: lastName.trim(), location: location.trim(), state: state.trim(), role, ...(companyName.trim() ? { companyName: companyName.trim() } : {}) });
        setMode('verify');
        setSuccess(result.message || 'A verification code was sent to your email address.');
        return;
      }

      if (mode === 'verify') {
        const result = await verifyEmail(email.trim(), otp);
        setOtp('');
        if (password && password.trim()) {
          try {
            const auth = await login(email.trim(), password);
            saveSession(auth);
            const actualRole = auth.user.role.toUpperCase();
            if (actualRole === 'ADMIN') {
              navigate('/admin-dashboard', { replace: true });
            } else if (actualRole === 'OWNER' || actualRole === 'BUYER') {
              navigate('/owner-dashboard', { replace: true });
            } else if (actualRole === 'PARTNER' || actualRole === 'TRANSPORTER' || actualRole === 'LOGISTICS_PARTNER') {
              navigate('/transport-jobs', { replace: true });
            } else {
              navigate('/farmer-dashboard', { replace: true });
            }
            return;
          } catch (loginErr) {
            // fallback to manual sign in prompt
          }
        }
        setMode('login');
        setSuccess(result.message || 'Email verified successfully. You can now sign in.');
        return;
      }

      const auth = await login(email.trim(), password);
      saveSession(auth);
      const actualRole = auth.user.role.toUpperCase();
      if (actualRole === 'ADMIN') {
        navigate('/admin-dashboard', { replace: true });
      } else if (actualRole === 'OWNER' || actualRole === 'BUYER') {
        navigate('/owner-dashboard', { replace: true });
      } else if (actualRole === 'PARTNER' || actualRole === 'TRANSPORTER' || actualRole === 'LOGISTICS_PARTNER') {
        navigate('/transport-jobs', { replace: true });
      } else {
        navigate('/farmer-dashboard', { replace: true });
      }
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Unable to connect. Check that the API is running and try again.';
      if (mode === 'login' && (message.includes('ACCOUNT_NOT_VERIFIED') || message.toLowerCase().includes('enter the 6-digit code'))) {
        setMode('verify');
        try {
          const result = await resendEmailVerification(email.trim());
          setSuccess(result.message || 'A new verification code was sent to your email.');
        } catch (resendError) {
          const resendMsg = resendError instanceof Error ? resendError.message : message;
          if (resendMsg.toLowerCase().includes('already verified')) {
            setMode('login');
            setError('This email is already verified. Please enter your password to sign in.');
          } else {
            setError(resendMsg);
          }
        }
      } else {
        setError(message);
      }
    } finally {
      setBusy(false);
    }
  };

  const resendCode = async () => {
    setError('');
    setSuccess('');
    setBusy(true);
    try {
      const result = await resendEmailVerification(email.trim());
      setSuccess(result.message || 'A new verification code was sent.');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to resend the verification code.');
    } finally { setBusy(false); }
  };

  const inputClass = 'w-full rounded-xl border border-border bg-background px-3.5 py-3 text-sm outline-none transition focus:border-primary focus:ring-4 focus:ring-primary/10';

  return (
    <main className="min-h-screen bg-[#f7f8f4] lg:grid lg:grid-cols-[1fr_1fr]">
      <section className="relative hidden overflow-hidden bg-[#123d28] p-12 text-white lg:flex lg:flex-col lg:justify-between">
        <div className="absolute -right-36 -top-24 h-[32rem] w-[32rem] rounded-full border border-white/10" />
        <div className="absolute -right-12 -top-1 h-[25rem] w-[25rem] rounded-full border border-white/10" />
        <Link to="/" className="relative flex items-center gap-3 text-white">
          <span className="grid h-11 w-11 place-items-center rounded-2xl bg-[#d6a944] text-[#123d28]"><Sprout size={24} /></span>
          <span className="font-semibold tracking-tight">KisanUnnati <span className="text-[#e4bd69]">Nexus</span></span>
        </Link>
        <div className="relative max-w-xl py-16">
          <p className="mb-5 inline-flex items-center gap-2 rounded-full border border-white/20 px-3 py-1.5 text-xs text-white/80"><Leaf size={14} /> One connected agricultural supply chain</p>
          <h1 className="text-5xl font-semibold leading-[1.08] tracking-tight">Better connections.<br /><span className="text-[#e4bd69]">Stronger harvests.</span></h1>
          <p className="mt-6 max-w-md leading-7 text-white/70">Bring produce, buyers and transport partners together in a simpler way to plan and move agricultural goods.</p>
          <div className="mt-10 grid grid-cols-3 gap-3">
            {[['01', 'List produce'], ['02', 'Find a buyer'], ['03', 'Track delivery']].map(([number, label]) => <div key={number} className="rounded-2xl border border-white/15 bg-white/5 p-4"><p className="text-xs text-[#e4bd69]">{number}</p><p className="mt-2 text-sm font-medium">{label}</p></div>)}
          </div>
        </div>
        <p className="relative text-xs text-white/50">A digital workspace for India’s agricultural community</p>
      </section>

      <section className="flex min-h-screen items-center justify-center px-5 py-10 sm:px-10">
        <div className="w-full max-w-md">
          <Link to="/" className="mb-10 inline-flex items-center gap-2 text-sm text-muted-foreground hover:text-foreground lg:hidden"><ArrowLeft size={16} /> Back to home</Link>
          <div className="mb-8">
            <span className="mb-5 grid h-12 w-12 place-items-center rounded-2xl bg-[#e5f1e5] text-[#24633d] lg:hidden"><Sprout size={25} /></span>
            <p className="text-sm font-semibold text-[#39834e]">KISANUNNATI NEXUS</p>
            <h2 className="mt-2 text-3xl font-semibold tracking-tight text-[#18251d]">{mode === 'login' ? 'Welcome back' : mode === 'verify' ? 'Verify your email' : 'Create your account'}</h2>
            <p className="mt-2 text-sm leading-6 text-muted-foreground">{mode === 'login' ? 'Sign in to manage produce, procurement and deliveries.' : mode === 'verify' ? `Enter the 6-digit code sent to ${email}. You must verify before signing in.` : 'Join the marketplace and start coordinating your supply chain.'}</p>
          </div>

          <div className="mb-6 grid grid-cols-2 rounded-xl bg-[#e9ece6] p-1">
            {(['login', 'register'] as const).map((item) => <button key={item} type="button" onClick={() => { setMode(item); setError(''); setSuccess(''); }} className={`rounded-lg py-2.5 text-sm font-medium transition ${mode === item ? 'bg-white text-[#1b3f2a] shadow-sm' : 'text-muted-foreground hover:text-foreground'}`}>{item === 'login' ? 'Sign in' : 'Create account'}</button>)}
          </div>

          {mode === 'login' && (
            <div className="mb-5 p-4 bg-slate-900 rounded-2xl border border-slate-800 shadow-xl space-y-2.5 text-white">
              <div className="flex items-center justify-between">
                <span className="text-xs font-bold text-slate-300 uppercase tracking-wider flex items-center gap-1.5">
                  <span className="w-2 h-2 rounded-full bg-emerald-400 animate-pulse" />
                  Quick-Login Role Accounts:
                </span>
                <span className="text-[10px] text-slate-400 font-mono">Click to autofill</span>
              </div>
              <div className="grid grid-cols-2 gap-2.5 text-xs">
                <button
                  type="button"
                  onClick={() => { setEmail('farmer@kisanunnati.local'); setPassword('Demo@12345'); }}
                  className="p-2.5 rounded-xl bg-slate-800 hover:bg-slate-700/90 text-white font-semibold text-left border border-emerald-500/30 hover:border-emerald-400 transition-all flex flex-col gap-0.5 group shadow-sm cursor-pointer"
                >
                  <span className="flex items-center gap-1 text-emerald-400 group-hover:text-emerald-300 font-bold">
                    🌾 Farmer Login
                  </span>
                  <span className="text-[10px] text-slate-400 font-mono">farmer@kisanunnati.local</span>
                </button>
                <button
                  type="button"
                  onClick={() => { setEmail('buyer@kisanunnati.local'); setPassword('Demo@12345'); }}
                  className="p-2.5 rounded-xl bg-slate-800 hover:bg-slate-700/90 text-white font-semibold text-left border border-blue-500/30 hover:border-blue-400 transition-all flex flex-col gap-0.5 group shadow-sm cursor-pointer"
                >
                  <span className="flex items-center gap-1 text-blue-400 group-hover:text-blue-300 font-bold">
                    🏢 Business ID
                  </span>
                  <span className="text-[10px] text-slate-400 font-mono">buyer@kisanunnati.local</span>
                </button>
                <button
                  type="button"
                  onClick={() => { setEmail('logistics@kisanunnati.local'); setPassword('Demo@12345'); }}
                  className="p-2.5 rounded-xl bg-slate-800 hover:bg-slate-700/90 text-white font-semibold text-left border border-purple-500/30 hover:border-purple-400 transition-all flex flex-col gap-0.5 group shadow-sm cursor-pointer"
                >
                  <span className="flex items-center gap-1 text-purple-400 group-hover:text-purple-300 font-bold">
                    🚚 Transporter ID
                  </span>
                  <span className="text-[10px] text-slate-400 font-mono">logistics@kisanunnati.local</span>
                </button>
                <button
                  type="button"
                  onClick={() => { setEmail('admin@kisanunnati.local'); setPassword('Demo@12345'); }}
                  className="p-2.5 rounded-xl bg-slate-800 hover:bg-slate-700/90 text-white font-semibold text-left border border-amber-500/30 hover:border-amber-400 transition-all flex flex-col gap-0.5 group shadow-sm cursor-pointer"
                >
                  <span className="flex items-center gap-1 text-amber-400 group-hover:text-amber-300 font-bold">
                    🛡️ Admin ID
                  </span>
                  <span className="text-[10px] text-slate-400 font-mono">admin@kisanunnati.local</span>
                </button>
              </div>
            </div>
          )}

          <form onSubmit={submit} className="space-y-4">
            {mode === 'register' && <>
              <div className="grid grid-cols-2 gap-3">
                <label className="space-y-1.5 text-xs font-medium text-foreground">First name<input className={inputClass} autoComplete="given-name" value={firstName} onChange={(e) => setFirstName(e.target.value)} required /></label>
                <label className="space-y-1.5 text-xs font-medium text-foreground">Last name<input className={inputClass} autoComplete="family-name" value={lastName} onChange={(e) => setLastName(e.target.value)} required /></label>
              </div>
              <label className="block space-y-1.5 text-xs font-medium text-foreground">I’m joining as<select className={inputClass} value={role} onChange={(e) => setRole(e.target.value as Role)}><option value="FARMER">Farmer</option><option value="OWNER">Buyer / business</option><option value="PARTNER">Transport partner</option></select></label>
              {role === 'OWNER' && <label className="block space-y-1.5 text-xs font-medium text-foreground">Business name<input className={inputClass} value={companyName} onChange={(e) => setCompanyName(e.target.value)} /></label>}
              <div className="grid grid-cols-2 gap-3">
                <label className="space-y-1.5 text-xs font-medium text-foreground">Phone<input className={inputClass} type="tel" inputMode="numeric" autoComplete="tel" minLength={10} maxLength={10} value={phone} onChange={(e) => setPhone(e.target.value.replace(/\D/g, '').slice(0, 10))} required /></label>
                <label className="space-y-1.5 text-xs font-medium text-foreground">State<input className={inputClass} autoComplete="address-level1" value={state} onChange={(e) => setState(e.target.value)} required /></label>
              </div>
              <label className="block space-y-1.5 text-xs font-medium text-foreground">Village / city<input className={inputClass} autoComplete="address-level2" value={location} onChange={(e) => setLocation(e.target.value)} required /></label>
            </>}
            {mode !== 'verify' && <label className="block space-y-1.5 text-xs font-medium text-foreground">Email address<span className="relative block"><Mail size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-muted-foreground" /><input className={`${inputClass} pl-10`} type="email" autoComplete="email" placeholder="you@example.com" value={email} onChange={(e) => setEmail(e.target.value)} required /></span></label>}
            {mode === 'verify' ? <label className="block space-y-1.5 text-xs font-medium text-foreground">Email verification code<input className={`${inputClass} text-center text-xl tracking-[0.4em]`} type="text" inputMode="numeric" autoComplete="one-time-code" maxLength={6} placeholder="000000" value={otp} onChange={(e) => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))} required /></label> : <label className="block space-y-1.5 text-xs font-medium text-foreground">Password<span className="relative block"><LockKeyhole size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-muted-foreground" /><input className={`${inputClass} pl-10 pr-11`} type={showPassword ? 'text' : 'password'} autoComplete={mode === 'login' ? 'current-password' : 'new-password'} minLength={8} placeholder="At least 8 characters" value={password} onChange={(e) => setPassword(e.target.value)} required /><button type="button" onClick={() => setShowPassword((v) => !v)} className="absolute right-3.5 top-1/2 -translate-y-1/2 text-muted-foreground" aria-label={showPassword ? 'Hide password' : 'Show password'}>{showPassword ? <EyeOff size={16} /> : <Eye size={16} />}</button></span></label>}
            {mode === 'verify' && (
              <div className="flex items-center justify-between text-sm">
                <button type="button" onClick={resendCode} disabled={busy} className="font-medium text-[#286642] hover:underline disabled:opacity-60 cursor-pointer">
                  Resend code
                </button>
                <button type="button" onClick={() => { setMode('login'); setError(''); setSuccess(''); }} className="font-medium text-gray-500 hover:text-gray-900 hover:underline cursor-pointer">
                  Back to Sign In
                </button>
              </div>
            )}
            {success && mode === 'login' && <p role="status" className="rounded-xl border border-green-200 bg-green-50 px-3.5 py-3 text-sm text-green-800">{success}</p>}
            {error && <p role="alert" className="rounded-xl border border-red-200 bg-red-50 px-3.5 py-3 text-sm text-red-700">{error}</p>}
            <button type="submit" disabled={busy} className="flex w-full items-center justify-center gap-2 rounded-xl bg-[#1e6039] px-4 py-3.5 text-sm font-semibold text-white shadow-sm transition hover:bg-[#174b2c] disabled:cursor-not-allowed disabled:opacity-60">{busy ? <><LoaderCircle size={17} className="animate-spin" /> Please wait…</> : mode === 'login' ? 'Sign in to your account' : mode === 'verify' ? 'Verify email' : 'Create account'}<span className="sr-only">{busy ? 'loading' : ''}</span></button>
          </form>
          <p className="mt-6 text-center text-xs leading-5 text-muted-foreground">By continuing, you agree to use KisanUnnati Nexus responsibly. Your account is created and verified by the platform API.</p>
          <div className="mt-8 flex items-center justify-center gap-5 text-xs text-muted-foreground"><span className="inline-flex items-center gap-1.5"><MapPin size={13} /> Built for India</span><span className="inline-flex items-center gap-1.5"><UserRound size={13} /> Role based access</span><span className="inline-flex items-center gap-1.5"><Phone size={13} /> Mobile ready</span></div>
        </div>
      </section>
    </main>
  );
}
