import { useEffect, useRef, useState } from 'react';
import type { DemoRole, StageMessage } from '../../types/arena';

interface Props {
  pitchId: string;
  role: DemoRole;
}

export default function LiveStageChat({ pitchId, role }: Props) {
  const [messages, setMessages] = useState<StageMessage[]>([]);
  const [text, setText] = useState('');
  const [sending, setSending] = useState(false);
  const [connected, setConnected] = useState(false);
  const endRef = useRef<HTMLDivElement | null>(null);

 useEffect(() => {
    if (!pitchId) return;

    const es = new EventSource(`/api/pitches/${pitchId}/stream`);

    function handleIncoming(event: MessageEvent) {
      try {
        const data = JSON.parse(event.data);
        if (data.isPrivate || data.type === 'PRIVATE_ASSESSMENT') return;

        const nextMsg: StageMessage = {
          id: String(data.id || Date.now() + Math.random()),
          senderName: data.senderName || 'Investor',
          senderRole: data.senderRole || 'Investor',
          content: data.content || '',
          timestamp: data.timestamp || new Date().toISOString(),
        };

        setMessages((prev) => [...prev, nextMsg]);
      } catch {
        // skip non-json keepalive pings
      }
    }

    es.onopen = () => setConnected(true);
    es.onerror = () => setConnected(false);
    es.onmessage = handleIncoming;
    es.addEventListener('question', handleIncoming);
    es.addEventListener('reply', handleIncoming);

    return () => {
      es.close();
      setConnected(false);
    };
  }, [pitchId]);

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  async function handleReply(e: React.FormEvent) {
    e.preventDefault();
    if (role !== 'Founder' || !text.trim()) return;

    setSending(true);
    try {
      const res = await fetch(`/api/pitches/${pitchId}/reply`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ content: text.trim() }),
      });
      if (res.ok) {
        setText('');
      }
    } finally {
      setSending(false);
    }
  }

  return (
    <div className="flex flex-col h-[480px] bg-white border border-gray-200 rounded-xl">
      <div className="flex items-center justify-between px-4 py-3 border-b border-gray-200">
        <h3 className="text-sm font-semibold text-gray-800">Live Q&A Stage</h3>
        <span className="text-xs text-gray-500">
          {connected ? 'Connected' : 'Connecting...'}
        </span>
      </div>

      <div className="flex-1 overflow-y-auto p-4 space-y-3">
        {messages.length === 0 ? (
          <p className="text-sm text-gray-400 text-center mt-8">
            No questions yet.
          </p>
        ) : (
          messages.map((m) => {
            const isFounder = m.senderRole === 'Founder';
            return (
              <div
                key={m.id}
                className={`flex flex-col ${
                  isFounder ? 'items-end' : 'items-start'
                }`}
              >
                <span className="text-xs text-gray-500 mb-1">
                  {m.senderName}
                </span>
                <div
                  className={`max-w-[78%] rounded-xl px-3.5 py-2 text-sm ${
                    isFounder
                      ? 'bg-blue-600 text-white'
                      : 'bg-gray-100 text-gray-800'
                  }`}
                >
                  {m.content}
                </div>
              </div>
            );
          })
        )}
        <div ref={endRef} />
      </div>

      <form
        onSubmit={handleReply}
        className="flex gap-2 p-3 border-t border-gray-200"
      >
        <input
          type="text"
          value={text}
          onChange={(e) => setText(e.target.value)}
          disabled={role !== 'Founder' || sending}
          placeholder={
            role === 'Founder'
              ? 'Write your reply...'
              : `${role} view (Founder only)`
          }
          className="flex-1 border border-gray-300 rounded-lg px-3 py-2 text-sm disabled:bg-gray-100"
        />
        <button
          type="submit"
          disabled={role !== 'Founder' || sending || !text.trim()}
          className="px-4 py-2 bg-blue-600 text-white text-sm rounded-lg hover:bg-blue-700 disabled:bg-gray-300"
        >
          Send
        </button>
      </form>
    </div>
  );
}