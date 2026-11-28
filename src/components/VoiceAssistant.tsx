import { useState, useEffect, useRef } from 'react';
import { motion, AnimatePresence } from 'motion/react';
import {
  Mic, MicOff, X, Send, Bot, User, Sparkles, TrendingUp, Truck, CheckCircle2, AlertCircle
} from 'lucide-react';
import { askAiAssistant } from '@/lib/api-client';

interface VoiceAssistantProps {
  open: boolean;
  onClose: () => void;
  onNavigate?: (section: any) => void;
}

export function VoiceAssistant({ open, onClose, onNavigate }: VoiceAssistantProps) {
  const [messages, setMessages] = useState<Array<{ sender: 'user' | 'assistant'; text: string; source?: string }>>([
    {
      sender: 'assistant',
      text: 'Namaste! I am your KisanUnnati Agricultural AI Assistant. Ask me about prevailing mandi rates, active shipments, procurement orders, or market trends.',
      source: 'KisanUnnati Platform AI'
    }
  ]);
  const [inputText, setInputText] = useState('');
  const [isListening, setIsListening] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const recognitionRef = useRef<any>(null);
  const scrollRef = useRef<HTMLDivElement>(null);

  // Initialize Speech Recognition if supported
  useEffect(() => {
    const SpeechRecognition = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition;
    if (SpeechRecognition) {
      const recognition = new SpeechRecognition();
      recognition.continuous = false;
      recognition.interimResults = false;
      recognition.lang = 'en-IN';

      recognition.onresult = (event: any) => {
        const transcript = event.results[0][0].transcript;
        if (transcript) {
          handleSendQuery(transcript);
        }
        setIsListening(false);
      };

      recognition.onerror = () => {
        setIsListening(false);
      };

      recognition.onend = () => {
        setIsListening(false);
      };

      recognitionRef.current = recognition;
    }
  }, []);

  useEffect(() => {
    if (scrollRef.current) {
      scrollRef.current.scrollTop = scrollRef.current.scrollHeight;
    }
  }, [messages, isLoading]);

  const toggleListen = () => {
    if (!recognitionRef.current) {
      alert('Speech recognition is not supported in this browser. Please type your query below.');
      return;
    }
    if (isListening) {
      recognitionRef.current.stop();
      setIsListening(false);
    } else {
      setIsListening(true);
      recognitionRef.current.start();
    }
  };

  const handleSendQuery = async (queryText?: string) => {
    const q = (queryText || inputText).trim();
    if (!q) return;

    setMessages(prev => [...prev, { sender: 'user', text: q }]);
    setInputText('');
    setIsLoading(true);

    try {
      const res = await askAiAssistant(q);
      setMessages(prev => [...prev, {
        sender: 'assistant',
        text: res.answer,
        source: res.source
      }]);
    } catch (e: any) {
      setMessages(prev => [...prev, {
        sender: 'assistant',
        text: 'Unable to connect to the assistant service. Please verify backend connectivity.',
        source: 'Error Handler'
      }]);
    } finally {
      setIsLoading(false);
    }
  };

  if (!open) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-xs">
      <motion.div
        initial={{ opacity: 0, scale: 0.95 }}
        animate={{ opacity: 1, scale: 1 }}
        exit={{ opacity: 0, scale: 0.95 }}
        className="w-full max-w-xl bg-white rounded-2xl shadow-2xl border border-gray-100 flex flex-col h-[560px] overflow-hidden"
      >
        {/* Header */}
        <div className="px-5 py-4 border-b border-gray-100 flex items-center justify-between bg-emerald-600 text-white">
          <div className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-xl bg-white/20 flex items-center justify-center backdrop-blur-xs">
              <Bot className="w-5 h-5 text-white" />
            </div>
            <div>
              <h2 className="text-base font-semibold leading-tight">KisanUnnati AI Assistant</h2>
              <p className="text-xs text-emerald-100">Grounded in real AGMARKNET prices & platform logistics</p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-1.5 rounded-lg text-white/80 hover:text-white hover:bg-white/10 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Message Thread */}
        <div ref={scrollRef} className="flex-1 p-4 overflow-y-auto space-y-3.5 bg-gray-50/60">
          {messages.map((m, idx) => (
            <div
              key={idx}
              className={`flex gap-2.5 ${m.sender === 'user' ? 'justify-end' : 'justify-start'}`}
            >
              {m.sender === 'assistant' && (
                <div className="w-7 h-7 rounded-lg bg-emerald-100 flex items-center justify-center text-emerald-700 shrink-0 mt-1">
                  <Bot className="w-4 h-4" />
                </div>
              )}
              <div
                className={`max-w-[85%] rounded-2xl px-4 py-3 text-sm shadow-2xs whitespace-pre-line ${
                  m.sender === 'user'
                    ? 'bg-emerald-600 text-white rounded-br-xs'
                    : 'bg-white text-gray-800 border border-gray-200/80 rounded-bl-xs'
                }`}
              >
                {m.text}
                {m.source && (
                  <div className="mt-1.5 pt-1.5 border-t border-gray-100 text-[10px] text-gray-400 font-mono flex items-center gap-1">
                    <Sparkles className="w-3 h-3 text-emerald-500" />
                    Source: {m.source}
                  </div>
                )}
              </div>
              {m.sender === 'user' && (
                <div className="w-7 h-7 rounded-lg bg-emerald-600 flex items-center justify-center text-white shrink-0 mt-1">
                  <User className="w-4 h-4" />
                </div>
              )}
            </div>
          ))}

          {isLoading && (
            <div className="flex gap-2.5 justify-start">
              <div className="w-7 h-7 rounded-lg bg-emerald-100 flex items-center justify-center text-emerald-700 shrink-0">
                <Bot className="w-4 h-4" />
              </div>
              <div className="bg-white border border-gray-200/80 rounded-2xl px-4 py-3 text-sm text-gray-500 flex items-center gap-2">
                <span className="w-2 h-2 rounded-full bg-emerald-500 animate-ping" />
                Consulting real platform records...
              </div>
            </div>
          )}
        </div>

        {/* Quick Prompts */}
        <div className="px-4 py-2 border-t border-gray-100 bg-white flex flex-wrap gap-1.5 text-xs">
          <button
            onClick={() => handleSendQuery('What are today\'s market rates for wheat and tomato?')}
            className="px-2.5 py-1 rounded-full bg-gray-100 hover:bg-gray-200 text-gray-700 transition-colors"
          >
            🌾 Today's Mandi Rates
          </button>
          <button
            onClick={() => handleSendQuery('Check active freight shipments')}
            className="px-2.5 py-1 rounded-full bg-gray-100 hover:bg-gray-200 text-gray-700 transition-colors"
          >
            🚚 Active Shipments
          </button>
          <button
            onClick={() => handleSendQuery('How can I optimize route from Ludhiana to Delhi?')}
            className="px-2.5 py-1 rounded-full bg-gray-100 hover:bg-gray-200 text-gray-700 transition-colors"
          >
            🗺️ Route Optimization
          </button>
        </div>

        {/* Input Bar */}
        <div className="p-3 border-t border-gray-100 bg-white flex items-center gap-2">
          <button
            type="button"
            onClick={toggleListen}
            className={`p-2.5 rounded-xl transition-colors ${
              isListening
                ? 'bg-red-500 text-white animate-pulse'
                : 'bg-gray-100 text-gray-600 hover:bg-gray-200'
            }`}
            title={isListening ? 'Listening... click to stop' : 'Click to speak'}
          >
            {isListening ? <MicOff className="w-5 h-5" /> : <Mic className="w-5 h-5" />}
          </button>

          <input
            type="text"
            value={inputText}
            onChange={e => setInputText(e.target.value)}
            onKeyDown={e => e.key === 'Enter' && handleSendQuery()}
            placeholder={isListening ? 'Listening...' : 'Ask about mandi prices, suppliers, or routes...'}
            className="flex-1 px-4 py-2.5 text-sm rounded-xl border border-gray-200 focus:outline-hidden focus:ring-2 focus:ring-emerald-500"
          />

          <button
            type="button"
            onClick={() => handleSendQuery()}
            disabled={!inputText.trim() || isLoading}
            className="p-2.5 rounded-xl bg-emerald-600 text-white hover:bg-emerald-700 disabled:opacity-50 transition-colors"
          >
            <Send className="w-5 h-5" />
          </button>
        </div>
      </motion.div>
    </div>
  );
}

export default VoiceAssistant;
