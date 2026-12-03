import { useState } from 'react';
import type { DemoRole, PitchSetupData } from '../../types/arena';

interface Props {
  onStart: (pitchId: string, pitch: PitchSetupData, role: DemoRole) => void;
}

const roles: DemoRole[] = ['Founder', 'Host', 'Audience', 'Admin'];

export default function PitchSetupForm({ onStart }: Props) {
  const [pitchId, setPitchId] = useState('');
  const [role, setRole] = useState<DemoRole>('Founder');
  const [loading, setLoading] = useState(false);
  const [err, setErr] = useState('');

  const [pitch, setPitch] = useState<PitchSetupData>({
    companyName: '',
    askAmount: 0,
    equityOffered: 0,
    annualRevenue: 0,
    summary: '',
  });

  async function handlePdfUpload(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    if (!file) return;

    setLoading(true);
    setErr('');

    try {
      const formData = new FormData();
      formData.append('file', file);

      const res = await fetch('/api/pitches', {
        method: 'POST',
        body: formData,
      });

      if (!res.ok) {
        throw new Error('Failed to upload pitch PDF');
      }

      const data = await res.json();
      setPitchId(String(data.id || data.pitchId || ''));
      setPitch({
        companyName: data.companyName || '',
        askAmount: Number(data.askAmount || 0),
        equityOffered: Number(data.equityOffered || 0),
        annualRevenue: Number(data.annualRevenue || 0),
        summary: data.summary || '',
      });
    } catch (error) {
      setErr(error instanceof Error ? error.message : 'Upload failed');
    } finally {
      setLoading(false);
    }
  }

  function updateField(field: keyof PitchSetupData, value: string) {
    setPitch((prev) => ({
      ...prev,
      [field]:
        field === 'companyName' || field === 'summary' ? value : Number(value),
    }));
  }

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!pitchId) {
      setErr('Upload a PDF first');
      return;
    }
    onStart(pitchId, pitch, role);
  }

  return (
    <form
      onSubmit={handleSubmit}
      className="max-w-2xl mx-auto bg-white border border-gray-200 rounded-xl p-6 space-y-5 shadow-sm"
    >
      <div>
        <h2 className="text-xl font-semibold text-gray-900">Pitch Setup</h2>
        <p className="text-sm text-gray-500">
          Upload your pitch deck PDF and review the extracted details.
        </p>
      </div>

      <div className="bg-gray-50 border border-dashed border-gray-300 rounded-lg p-4">
        <label className="block text-sm font-medium text-gray-700 mb-2">
          Pitch Deck (PDF)
        </label>
        <input
          type="file"
          accept=".pdf"
          onChange={handlePdfUpload}
          disabled={loading}
          className="text-sm text-gray-600 file:mr-3 file:py-1.5 file:px-3 file:rounded-md file:border-0 file:bg-blue-600 file:text-white file:cursor-pointer"
        />
        {loading && (
          <p className="text-xs text-blue-600 mt-2">Reading PDF...</p>
        )}
      </div>

      {err && (
        <p className="text-sm text-red-600 bg-red-50 px-3 py-2 rounded-md">
          {err}
        </p>
      )}

      <div>
        <label className="block text-sm font-medium text-gray-700 mb-2">
          Demo Role
        </label>
        <div className="grid grid-cols-4 gap-2">
          {roles.map((r) => (
            <button
              key={r}
              type="button"
              onClick={() => setRole(r)}
              className={`py-2 px-3 rounded-lg text-sm border ${
                role === r
                  ? 'bg-blue-600 text-white border-blue-600'
                  : 'bg-white text-gray-700 border-gray-300 hover:bg-gray-50'
              }`}
            >
              {r}
            </button>
          ))}
        </div>
      </div>
     
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div className="sm:col-span-2">
          <label className="block text-sm font-medium text-gray-700 mb-1">
            Company Name
          </label>
          <input
            type="text"
            value={pitch.companyName}
            onChange={(e) => updateField('companyName', e.target.value)}
            required
            className="w-full border border-gray-300
            rounded-lg px-3 py-2 text-sm"
          />
        </div>

        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">
            Ask Amount ($)
          </label>
          <input
            type="number"
            value={pitch.askAmount}
            onChange={(e) => updateField('askAmount', e.target.value)}
            min={0}
            required
            className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm"
          />
        </div>

        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">
            Equity Offered (%)
          </label>
          <input
            type="number"
            step="0.1"
            value={pitch.equityOffered}
            onChange={(e) => updateField('equityOffered', e.target.value)}
            min={0}
            max={100}
            required
            className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm"
          />
        </div>

        <div className="sm:col-span-2">
          <label className="block text-sm font-medium text-gray-700 mb-1">
            Annual Revenue ($)
          </label>
          <input
            type="number"
            value={pitch.annualRevenue}
            onChange={(e) => updateField('annualRevenue', e.target.value)}
            min={0}
            required
            className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm"
          />
        </div>

        <div className="sm:col-span-2">
          <label className="block text-sm font-medium text-gray-700 mb-1">
            Summary
          </label>
          <textarea
            rows={3}
            value={pitch.summary}
            onChange={(e) => updateField('summary', e.target.value)}
            required
            className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm"
          />
        </div>
      </div>

      <button
        type="submit"
        disabled={loading || !pitchId}
        className="w-full bg-blue-600 text-white py-2.5 rounded-lg text-sm font-medium hover:bg-blue-700 disabled:bg-gray-300"
      >
        Start Live Session
      </button>
    </form>
  );
}