import { useState } from 'react';
import PitchSetupForm from './components/stage/PitchSetupForm';
import InvestorPanel from './components/stage/InvestorPanel';
import LiveStageChat from './components/stage/LiveStageChat';
import type {
  DemoRole,
  InvestorPersona,
  PitchSetupData,
} from './types/arena';

const initialInvestors: InvestorPersona[] = [
  { id: '1', name: 'Elena Vance', archetype: 'SaaS Shark', status: 'Listening' },
  { id: '2', name: 'Marcus Chen', archetype: 'Growth VC', status: 'Questioning' },
  { id: '3', name: 'Priya Nair', archetype: 'Unit Economics', status: 'Listening' },
  { id: '4', name: 'Devon Brooks', archetype: 'Brand Builder', status: 'Listening' },
  { id: '5', name: 'Victor Kroll', archetype: 'Royalty Hawk', status: 'Listening' },
];

export default function App() {
  const [pitchId, setPitchId] = useState('');
  const [pitch, setPitch] = useState<PitchSetupData | null>(null);
  const [role, setRole] = useState<DemoRole>('Founder');
  const [investors] = useState<InvestorPersona[]>(initialInvestors);

  function handleStart(id: string, data: PitchSetupData, selectedRole: DemoRole) {
    setPitchId(id);
    setPitch(data);
    setRole(selectedRole);
  }

  return (
    <div className="min-h-screen bg-gray-50 p-6">
      <header className="max-w-6xl mx-auto mb-6 flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">
            AI Investor Pitch Arena
          </h1>
          <p className="text-sm text-gray-500">
            Active Role: <span className="font-medium text-gray-800">{role}</span>
          </p>
        </div>

        {pitch && (
          <button
            onClick={() => {
              setPitchId('');
              setPitch(null);
            }}
            className="text-sm px-3 py-1.5 rounded-lg border border-gray-300 bg-white hover:bg-gray-100"
          >
            New Pitch
          </button>
        )}
      </header>

      <main className="max-w-6xl mx-auto space-y-6">
        {!pitch ? (
          <>
            <PitchSetupForm onStart={handleStart} />
            <div className="text-center">
              <button
                type="button"
                onClick={() =>
                  handleStart(
                    'demo-1',
                    {
                      companyName: 'EcoCharge AI',
                      askAmount: 250000,
                      equityOffered: 10,
                      annualRevenue: 120000,
                      summary:
                        'Smart EV charging optimizer for apartment buildings.',
                    },
                    'Founder'
                  )
                }
                className="text-xs text-blue-600 underline hover:text-blue-800"
              >
                Preview Live Stage without Backend
              </button>
            </div>
          </>
        ) : (
          <>
            <div className="bg-white border border-gray-200 rounded-xl p-4 flex flex-wrap gap-6 text-sm">
              <div>
                <span className="text-gray-500">Startup: </span>
                <span className="font-semibold text-gray-900">
                  {pitch.companyName}
                </span>
              </div>
              <div>
                <span className="text-gray-500">Ask: </span>
                <span className="font-semibold text-gray-900">
                  ${pitch.askAmount.toLocaleString()} for {pitch.equityOffered}%
                </span>
              </div>
              <div>
                <span className="text-gray-500">Revenue: </span>
                <span className="font-semibold text-gray-900">
                  ${pitch.annualRevenue.toLocaleString()}/yr
                </span>
              </div>
            </div>

            <InvestorPanel investors={investors} activeSpeakerId="2" />
            <LiveStageChat pitchId={pitchId} role={role} />
          </>
        )}
      </main>
    </div>
  );
}