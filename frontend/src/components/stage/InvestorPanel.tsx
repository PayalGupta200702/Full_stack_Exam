import type { InvestorPersona, InvestorStatus } from '../../types/arena';

interface Props {
  investors: InvestorPersona[];
  activeSpeakerId?: string | null;
}

function getStatusColor(status: InvestorStatus) {
  if (status === 'Questioning') return 'bg-yellow-100 text-yellow-800';
  if (status === 'Offer Made') return 'bg-green-100 text-green-800';
  if (status === 'Out') return 'bg-red-100 text-red-700';
  return 'bg-gray-100 text-gray-700';
}

export default function InvestorPanel({ investors, activeSpeakerId }: Props) {
  return (
    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
      {investors.slice(0, 5).map((inv) => {
        const speaking =
          inv.id === activeSpeakerId || inv.status === 'Questioning';

        return (
          <div
            key={inv.id}
            className={`rounded-xl border p-4 bg-white transition ${
              speaking
                ? 'border-blue-500 ring-2 ring-blue-200'
                : 'border-gray-200'
            } ${inv.status === 'Out' ? 'opacity-60' : ''}`}
          >
            <span className="inline-block text-[11px] font-medium px-2 py-0.5 rounded bg-gray-800 text-white mb-2">
              {inv.archetype}
            </span>

            <h3 className="font-semibold text-gray-900 text-sm mb-2">
              {inv.name}
            </h3>

            <span
              className={`inline-block text-xs font-medium px-2.5 py-0.5 rounded-full ${getStatusColor(
                inv.status
              )}`}
            >
              {inv.status}
            </span>
          </div>
        );
      })}
    </div>
  );
}