import { useState } from 'react';
import { api } from '../../api/client';
import type { Pitch, Role } from '../../types/arena';

interface Props {
  onStart: (pitch: Pitch, role: Role) => void;
}

const ROLES: { id: Role; label: string; hint: string }[] = [
  { id: 'FOUNDER', label: 'Founder', hint: 'Answer investors, counter offers' },
  { id: 'HOST', label: 'Host', hint: 'Trigger turns, end the pitch' },
  { id: 'AUDIENCE', label: 'Audience', hint: 'Vote Invest or Pass' },
  { id: 'ADMIN', label: 'Admin', hint: 'Everything (solo demo)' },
];

const EMPTY: Pitch = { id: null, companyName: '', askAmount: 100000, equityOffered: 10, annualRevenue: 0, summary: '' };

export default function PitchSetupForm({ onStart }: Props) {
  const [pitch, setPitch] = useState<Pitch>(EMPTY);
  const [role, setRole] = useState<Role>('ADMIN');
  const [fileName, setFileName] = useState('');
  const [joinId, setJoinId] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const set = <K extends keyof Pitch>(key: K, value: Pitch[K]) => setPitch((p) => ({ ...p, [key]: value }));
  const num = (v: string) => (v === '' ? 0 : Number(v));

  async function handleFile(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    if (!file) return;
    setBusy(true);
    setError('');
    try {
      const extracted = await api.uploadPitchPdf(file);
      setPitch(extracted);
      setFileName(file.name);
    } catch (err) {
      setError(`PDF upload failed: ${(err as Error).message}`);
    } finally {
      setBusy(false);
    }
  }

  async function start() {
    if (!pitch.companyName.trim()) {
      setError('Company name is required');
      return;
    }
    setBusy(true);
    setError('');
    try {
      const saved = pitch.id != null ? await api.updatePitch(pitch.id, pitch) : await api.createPitch(pitch);
      onStart(saved, role);
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function join() {
    const id = Number(joinId);
    if (!id) {
      setError('Enter a valid session number');
      return;
    }
    setBusy(true);
    setError('');
    try {
      onStart(await api.getPitch(id), role);
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  const field = 'w-full rounded-lg border border-slate-700 bg-slate-900 px-3 py-2 text-sm outline-none focus:border-indigo-400';
  const label = 'mb-1 block text-xs font-medium uppercase tracking-wide text-slate-400';

  return (
    <div className="mx-auto max-w-3xl space-y-6 p-6">
      <header>
        <h1 className="text-3xl font-bold">AI Investor Pitch Arena</h1>
        <p className="text-slate-400">Pitch to five AI investors, negotiate live, and get a scorecard.</p>
      </header>

      <section className="space-y-4 rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
        <h2 className="text-lg font-semibold">1. Upload your pitch (optional)</h2>
        <label className="flex cursor-pointer items-center justify-between rounded-lg border border-dashed border-slate-600 px-4 py-3 text-sm hover:border-indigo-400">
          <span>{fileName || 'Choose a pitch PDF...'}</span>
          <span className="rounded bg-indigo-500 px-3 py-1 text-xs font-semibold">Browse</span>
          <input type="file" accept="application/pdf" className="hidden" onChange={handleFile} disabled={busy} />
        </label>

        <h2 className="pt-2 text-lg font-semibold">2. Check the details</h2>
        <div className="grid gap-4 sm:grid-cols-2">
          <div className="sm:col-span-2">
            <label className={label}>Company name</label>
            <input className={field} value={pitch.companyName} onChange={(e) => set('companyName', e.target.value)} />
          </div>
          <div>
            <label className={label}>Ask amount ($)</label>
            <input className={field} type="number" min={0} value={pitch.askAmount} onChange={(e) => set('askAmount', num(e.target.value))} />
          </div>
          <div>
            <label className={label}>Equity offered (%)</label>
            <input className={field} type="number" min={0.1} max={100} step={0.1} value={pitch.equityOffered} onChange={(e) => set('equityOffered', num(e.target.value))} />
          </div>
          <div className="sm:col-span-2">
            <label className={label}>Annual revenue ($)</label>
            <input className={field} type="number" min={0} value={pitch.annualRevenue} onChange={(e) => set('annualRevenue', num(e.target.value))} />
          </div>
          <div className="sm:col-span-2">
            <label className={label}>Summary</label>
            <textarea className={`${field} h-28 resize-none`} value={pitch.summary} onChange={(e) => set('summary', e.target.value)} />
          </div>
        </div>

        <h2 className="pt-2 text-lg font-semibold">3. Pick your role</h2>
        <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
          {ROLES.map((r) => (
            <button
              key={r.id}
              onClick={() => setRole(r.id)}
              className={`rounded-xl border px-3 py-2 text-left text-sm transition ${
                role === r.id ? 'border-indigo-400 bg-indigo-500/20' : 'border-slate-700 hover:border-slate-500'
              }`}
            >
              <div className="font-semibold">{r.label}</div>
              <div className="text-xs text-slate-400">{r.hint}</div>
            </button>
          ))}
        </div>

        {error && <p className="rounded-lg bg-red-500/10 px-3 py-2 text-sm text-red-300">{error}</p>}

        <button
          onClick={start}
          disabled={busy}
          className="w-full rounded-xl bg-indigo-500 px-4 py-3 font-semibold transition hover:bg-indigo-400 disabled:opacity-50"
        >
          {busy ? 'Working...' : 'Start live pitch'}
        </button>
      </section>

      <section className="space-y-3 rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
        <h2 className="text-lg font-semibold">Or join a running session</h2>
        <p className="text-sm text-slate-400">Use the session number shown in the header of the founder's screen. Your role above is used.</p>
        <div className="flex gap-3">
          <input className={field} placeholder="Session number" value={joinId} onChange={(e) => setJoinId(e.target.value)} />
          <button onClick={join} disabled={busy} className="rounded-lg border border-slate-600 px-4 text-sm font-semibold hover:border-indigo-400 disabled:opacity-50">
            Join
          </button>
        </div>
      </section>
    </div>
  );
}
