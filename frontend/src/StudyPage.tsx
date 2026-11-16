import { useMemo, useState } from 'react';
import { api } from './api';
import { QUESTIONS, SUMMARIES, StudyQuestion } from './studyData';

export default function StudyPage() {
  const [tab, setTab] = useState<'questions' | 'summaries'>('questions');
  const [topicFilter, setTopicFilter] = useState<string>('Todos');
  const [currentIndex, setCurrentIndex] = useState(0);
  const [selected, setSelected] = useState<number | null>(null);
  const [checked, setChecked] = useState(false);
  const [score, setScore] = useState(0);
  const [total, setTotal] = useState(0);
  const [summaryId, setSummaryId] = useState<number>(SUMMARIES[0].id);
  const [llmText, setLlmText] = useState('');
  const [llmResult, setLlmResult] = useState('');
  const [llmLoading, setLlmLoading] = useState(false);

  const topics = useMemo(() => ['Todos', ...Array.from(new Set(QUESTIONS.map((q) => q.topic)))], []);
  const filtered = useMemo(
    () => (topicFilter === 'Todos' ? QUESTIONS : QUESTIONS.filter((q) => q.topic === topicFilter)),
    [topicFilter]
  );
  const question: StudyQuestion | undefined = filtered[currentIndex];

  function resetPractice() {
    setCurrentIndex(0);
    setSelected(null);
    setChecked(false);
    setScore(0);
    setTotal(0);
  }

  function checkAnswer() {
    if (selected === null || !question) return;
    setChecked(true);
    setTotal((t) => t + 1);
    if (selected === question.answer) setScore((s) => s + 1);
  }

  function nextQuestion() {
    if (currentIndex + 1 < filtered.length) {
      setCurrentIndex((i) => i + 1);
      setSelected(null);
      setChecked(false);
    }
  }

  const summary = SUMMARIES.find((s) => s.id === summaryId) ?? SUMMARIES[0];

  return (
    <div>
      <div className="card">
        <h2>Página de Estudos</h2>
        <div className="add-row">
          <button onClick={() => setTab('questions')}>Questões</button>
          <button onClick={() => setTab('summaries')}>Resumos</button>
        </div>
      </div>

      {tab === 'questions' && (
        <div className="card">
          <h2>Prática de Questões</h2>
          <div className="add-row" style={{ alignItems: 'center' }}>
            <label>
              Tópico:
              <select value={topicFilter} onChange={(e) => { setTopicFilter(e.target.value); resetPractice(); }}>
                {topics.map((t) => (
                  <option key={t} value={t}>{t}</option>
                ))}
              </select>
            </label>
            <span className="status">Pontuação: {score}/{total}</span>
            <button onClick={resetPractice}>Reiniciar</button>
          </div>

          {question ? (
            <div style={{ marginTop: '1rem' }}>
              <p><strong>{question.topic}</strong> — {question.question}</p>
              <ul style={{ listStyle: 'none', padding: 0 }}>
                {question.options.map((opt, idx) => (
                  <li key={idx} style={{ margin: '.35rem 0' }}>
                    <label style={{ cursor: 'pointer' }}>
                      <input
                        type="radio"
                        name="opt"
                        checked={selected === idx}
                        disabled={checked}
                        onChange={() => setSelected(idx)}
                      />
                      {' '}{opt}
                    </label>
                  </li>
                ))}
              </ul>
              {!checked ? (
                <button onClick={checkAnswer} disabled={selected === null}>Verificar</button>
              ) : (
                <div>
                  <p className="status" style={{ color: selected === question.answer ? '#22c55e' : '#ef4444' }}>
                    {selected === question.answer ? 'Correto!' : 'Errado.'}
                  </p>
                  <p className="status">{question.explanation}</p>
                  {currentIndex + 1 < filtered.length && (
                    <button onClick={nextQuestion}>Próxima</button>
                  )}
                </div>
              )}
            </div>
          ) : (
            <p className="status">Sem questões para este filtro.</p>
          )}
        </div>
      )}

      {tab === 'summaries' && (
        <div className="card">
          <h2>Resumos de Conteúdo</h2>
          <div className="add-row" style={{ alignItems: 'flex-start', flexWrap: 'wrap' }}>
            <ul style={{ listStyle: 'none', padding: 0, margin: 0, minWidth: 220 }}>
              {SUMMARIES.map((s) => (
                <li key={s.id} style={{ margin: '.25rem 0' }}>
                  <button onClick={() => setSummaryId(s.id)} style={{ textAlign: 'left' }}>
                    {s.topic} — {s.title}
                  </button>
                </li>
              ))}
            </ul>
            <div style={{ flex: 1, minWidth: 260 }}>
              <h3>{summary.title}</h3>
              <p className="status">{summary.content}</p>
            </div>
          </div>
        </div>
      )}

      <div className="card">
        <h2>Assistente LLM Local</h2>
        <textarea
          value={llmText}
          onChange={(e) => setLlmText(e.target.value)}
          placeholder="Cole texto para resumir/gerar questões..."
          rows={6}
          style={{ width: '100%' }}
        />
        <div className="add-row" style={{ marginTop: '.5rem' }}>
          <button
            disabled={llmLoading}
            onClick={async () => {
              setLlmLoading(true);
              try {
                const r = await api<{ result: string }>('/api/llm/summarize', { method: 'POST', body: JSON.stringify({ text: llmText }) });
                setLlmResult(r.result);
              } catch {
                setLlmResult('Erro ao resumir.');
              } finally {
                setLlmLoading(false);
              }
            }}
          >
            Resumir
          </button>
          <button
            disabled={llmLoading}
            onClick={async () => {
              setLlmLoading(true);
              try {
                const r = await api<{ result: string }>('/api/llm/questions', { method: 'POST', body: JSON.stringify({ text: llmText }) });
                setLlmResult(r.result);
              } catch {
                setLlmResult('Erro ao gerar questões.');
              } finally {
                setLlmLoading(false);
              }
            }}
          >
            Gerar questões
          </button>
        </div>
        {llmLoading && <p className="status">Processando...</p>}
        {llmResult && <pre style={{ whiteSpace: 'pre-wrap' }}>{llmResult}</pre>}
      </div>
    </div>
  );
}
