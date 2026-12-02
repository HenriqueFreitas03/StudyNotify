import { useEffect, useState } from 'react';
import { api } from './api';

interface Topic { id: number; name: string; color?: string; }
interface Question {
  id: number; text: string; options: string[]; correctAnswer: number;
  explanation?: string; category?: string; difficulty?: string; topic?: { id: number; name: string } | null;
}
interface Exercise { id: number; title: string; description?: string; difficulty?: string; topic?: { id: number; name: string } | null; }
interface AnswerResult { correct: boolean; chosen: number; correctAnswer: number; explanation: string; }
interface TopicMetrics { topicId: number | null; topicName: string; totalQuestions: number; answeredQuestions: number; correctAnswers: number; accuracyPercent: number; }
interface QuestionMetrics { totalQuestions: number; answeredQuestions: number; correctAnswers: number; accuracyPercent: number; byTopic: TopicMetrics[]; }
interface Summary { id: number; title: string; content?: string; topic?: { id: number; name: string } | null; }
interface SummaryCompleteness {
  id: number; topicId: number | null; topicName: string; title: string;
  sections: number; charCount: number; complete: boolean; missingSections: string[];
}
interface Flashcard { id: number; front: string; back?: string; topic?: { id: number; name: string } | null; }
interface StudyDocument { id: number; filename: string; contentType?: string; extractedText?: string; topic?: { id: number; name: string } | null; }
interface StudyNote { id: number; title: string; content?: string; topic?: { id: number; name: string } | null; }
interface StudySession { id: number; durationMinutes?: number; type: string; topic?: { id: number; name: string } | null; }

export default function StudyPage() {
  const [tab, setTab] = useState<'questions'|'summaries'|'flashcards'|'documents'|'pomodoro'|'notes'|'exercises'>('questions');
  const [topics, setTopics] = useState<Topic[]>([]);

  // questions
  const [filterTopicId, setFilterTopicId] = useState<number | null>(null);
  const [filterDifficulty, setFilterDifficulty] = useState<string>('');
  const [onlyWrong, setOnlyWrong] = useState(false);
  const [quiz, setQuiz] = useState<Question[]>([]);
  const [currentIndex, setCurrentIndex] = useState(0);
  const [selected, setSelected] = useState<number | null>(null);
  const [checked, setChecked] = useState(false);
  const [result, setResult] = useState<AnswerResult | null>(null);
  const [score, setScore] = useState(0);
  const [total, setTotal] = useState(0);
  const [metrics, setMetrics] = useState<QuestionMetrics | null>(null);
  const [loading, setLoading] = useState(false);

  // summaries
  const [summaries, setSummaries] = useState<Summary[]>([]);
  const [completeness, setCompleteness] = useState<SummaryCompleteness[]>([]);
  const [summaryId, setSummaryId] = useState<number | null>(null);
  const [newSummaryTitle, setNewSummaryTitle] = useState('');
  const [newSummaryContent, setNewSummaryContent] = useState('');
  const [enriching, setEnriching] = useState(false);
  const [enrichError, setEnrichError] = useState('');

  // flashcards
  const [flashcards, setFlashcards] = useState<Flashcard[]>([]);
  const [exercises, setExercises] = useState<Exercise[]>([]);
  const [newFront, setNewFront] = useState('');
  const [newBack, setNewBack] = useState('');
  const [flipped, setFlipped] = useState<Record<number, boolean>>({});

  // documents
  const [documents, setDocuments] = useState<StudyDocument[]>([]);
  const [uploading, setUploading] = useState(false);
  const [docText, setDocText] = useState<string>('');
  const [selectedDocTitle, setSelectedDocTitle] = useState<string>('');

  // notes
  const [notes, setNotes] = useState<StudyNote[]>([]);
  const [newNoteTitle, setNewNoteTitle] = useState('');
  const [newNoteContent, setNewNoteContent] = useState('');

  // pomodoro
  const [focusMin, setFocusMin] = useState(25);
  const [breakMin, setBreakMin] = useState(5);
  const [secondsLeft, setSecondsLeft] = useState(25 * 60);
  const [running, setRunning] = useState(false);
  const [isBreak, setIsBreak] = useState(false);
  const [sessions, setSessions] = useState<StudySession[]>([]);

  // llm
  const [llmText, setLlmText] = useState('');
  const [llmQuestion, setLlmQuestion] = useState('');
  const [llmResult, setLlmResult] = useState('');
  const [llmLoading, setLlmLoading] = useState(false);
  const [llmStatus, setLlmStatus] = useState<boolean | null>(null);

  const question: Question | undefined = quiz[currentIndex];
  const summary = summaries.find((s) => s.id === summaryId) ?? summaries[0];

  async function loadTopics() {
    try { setTopics(await api<Topic[]>('/api/topics')); } catch { /* ignore */ }
  }
  async function loadQuiz() {
    setLoading(true);
    try {
      const params = new URLSearchParams();
      if (filterTopicId !== null) params.set('topicId', String(filterTopicId));
      if (onlyWrong) params.set('onlyWrong', 'true');
      const qs = params.toString();
      const data = await api<Question[]>(`/api/questions/quiz${qs ? '?' + qs : ''}`);
      const filtered = filterDifficulty ? data.filter((q) => (q.difficulty || 'MEDIUM').toUpperCase() === filterDifficulty.toUpperCase()) : data;
      setQuiz(filtered);
      setCurrentIndex(0); setSelected(null); setChecked(false); setResult(null); setScore(0); setTotal(0);
    } catch { setQuiz([]); } finally { setLoading(false); }
  }
  async function loadMetrics() { try { setMetrics(await api<QuestionMetrics>('/api/metrics')); } catch { /* ignore */ } }
  async function loadSummaries() {
    try {
      const data = await api<Summary[]>('/api/summaries');
      setSummaries(data);
      if (data.length === 0) { setSummaryId(null); return; }
      if (summaryId === null || !data.some((s) => s.id === summaryId)) setSummaryId(data[0].id);
    } catch { /* ignore */ }
  }
  async function loadCompleteness() {
    try { setCompleteness(await api<SummaryCompleteness[]>('/api/content/completeness')); } catch { /* ignore */ }
  }
  async function loadFlashcards() { try { setFlashcards(await api<Flashcard[]>('/api/flashcards')); } catch { /* ignore */ } }
  async function loadExercises() { try { setExercises(await api<Exercise[]>('/api/exercises')); } catch { /* ignore */ } }
  async function loadDocuments() { try { setDocuments(await api<StudyDocument[]>('/api/documents')); } catch { /* ignore */ } }
  async function loadNotes() { try { setNotes(await api<StudyNote[]>('/api/notes')); } catch { /* ignore */ } }
  async function loadSessions() { try { setSessions(await api<StudySession[]>('/api/study-sessions')); } catch { /* ignore */ } }

  useEffect(() => {
    loadTopics(); loadQuiz(); loadMetrics(); loadSummaries(); loadCompleteness(); loadFlashcards(); loadDocuments(); loadNotes(); loadSessions(); loadExercises();
    try { api<{ enabled: boolean }>('/api/llm/status').then((r) => setLlmStatus(r.enabled)).catch(() => setLlmStatus(null)); } catch { /* ignore */ }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);
  useEffect(() => { loadQuiz(); /* eslint-disable-next-line */ }, [filterTopicId, onlyWrong, filterDifficulty]);

  // pomodoro timer
  useEffect(() => {
    if (!running) return;
    const id = setInterval(() => {
      setSecondsLeft((s) => {
        if (s <= 1) {
          // session complete
          clearInterval(id);
          handleSessionComplete();
          return 0;
        }
        return s - 1;
      });
    }, 1000);
    return () => clearInterval(id);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [running]);

  async function handleSessionComplete() {
    setRunning(false);
    const type = isBreak ? 'BREAK' : 'FOCUS';
    const dur = isBreak ? breakMin : focusMin;
    try {
      await api('/api/study-sessions', { method: 'POST', body: JSON.stringify({ durationMinutes: dur, type, startTime: new Date(Date.now() - dur*60000).toISOString().slice(0,19), endTime: new Date().toISOString().slice(0,19) }) });
      await loadSessions();
    } catch { /* ignore */ }
    // switch
    if (isBreak) {
      setIsBreak(false); setSecondsLeft(focusMin * 60);
    } else {
      setIsBreak(true); setSecondsLeft(breakMin * 60);
    }
  }

  function startPomodoro() {
    setSecondsLeft((isBreak ? breakMin : focusMin) * 60);
    setRunning(true);
  }
  function stopPomodoro() { setRunning(false); }
  function resetPomodoro() { setRunning(false); setIsBreak(false); setSecondsLeft(focusMin * 60); }

  async function checkAnswer() {
    if (selected === null || !question) return;
    try {
      const r = await api<AnswerResult>(`/api/questions/${question.id}/answer`, { method: 'POST', body: JSON.stringify({ chosen: selected }) });
      setChecked(true); setTotal((t) => t + 1);
      if (r.correct) setScore((s) => s + 1);
      setResult(r); await loadMetrics();
    } catch { /* ignore */ }
  }
  function nextQuestion() {
    if (currentIndex + 1 < quiz.length) { setCurrentIndex((i) => i + 1); setSelected(null); setChecked(false); setResult(null); }
  }
  function resetPractice() { setCurrentIndex(0); setSelected(null); setChecked(false); setResult(null); setScore(0); setTotal(0); }

  async function createSummary() {
    const title = newSummaryTitle.trim(); if (!title) return;
    try {
      await api('/api/summaries', { method: 'POST', body: JSON.stringify({ title, content: newSummaryContent }) });
      setNewSummaryTitle(''); setNewSummaryContent('');
      await loadSummaries();
      await loadCompleteness();
    } catch { /* ignore */ }
  }
  async function deleteSummary(id: number) {
    try { await api(`/api/summaries/${id}`, { method: 'DELETE' }); if (summaryId === id) { setSummaryId(null); setDocText(''); setSelectedDocTitle(''); } await loadSummaries(); await loadCompleteness(); } catch { /* ignore */ }
  }
  async function enrichAll(force = false) {
    setEnriching(true);
    setEnrichError('');
    try {
      await api(`/api/content/enrich${force ? '?force=true' : ''}`, { method: 'POST' });
      await loadSummaries();
      await loadCompleteness();
    } catch {
      setEnrichError('Falha ao enriquecer os resumos. Tente novamente.');
    } finally { setEnriching(false); }
  }
  async function enrichSummary(id: number) {
    setEnriching(true);
    setEnrichError('');
    try {
      await api(`/api/content/enrich/${id}`, { method: 'POST' });
      await loadSummaries();
      await loadCompleteness();
    } catch {
      setEnrichError('Falha ao enriquecer o resumo selecionado.');
    } finally { setEnriching(false); }
  }

  async function createFlashcard() {
    const front = newFront.trim(); if (!front) return;
    try {
      await api('/api/flashcards', { method: 'POST', body: JSON.stringify({ front, back: newBack }) });
      setNewFront(''); setNewBack('');
      await loadFlashcards();
    } catch { /* ignore */ }
  }
  async function deleteFlashcard(id: number) {
    try { await api(`/api/flashcards/${id}`, { method: 'DELETE' }); await loadFlashcards(); } catch { /* ignore */ }
  }

  async function uploadDocument(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0]; if (!file) return;
    setUploading(true);
    try {
      const fd = new FormData();
      fd.append('file', file);
      const res = await fetch('/api/documents/upload', { method: 'POST', body: fd });
      if (!res.ok) throw new Error('upload failed');
      await loadDocuments();
    } catch { /* ignore */ } finally { setUploading(false); e.target.value = ''; }
  }
  async function viewDocText(id: number) {
    try {
      const r = await api<{ text: string }>(`/api/documents/${id}/text`);
      const d = documents.find((x) => x.id === id);
      setSelectedDocTitle(d?.filename || '');
      setDocText(r.text);
    } catch { setDocText(''); setSelectedDocTitle(''); }
  }
  async function deleteDocument(id: number) {
    try { await api(`/api/documents/${id}`, { method: 'DELETE' }); await loadDocuments(); setDocText(''); setSelectedDocTitle(''); } catch { /* ignore */ }
  }

  async function createNote() {
    const title = newNoteTitle.trim(); if (!title) return;
    try {
      await api('/api/notes', { method: 'POST', body: JSON.stringify({ title, content: newNoteContent }) });
      setNewNoteTitle(''); setNewNoteContent('');
      await loadNotes();
    } catch { /* ignore */ }
  }
  async function deleteNote(id: number) {
    try { await api(`/api/notes/${id}`, { method: 'DELETE' }); await loadNotes(); } catch { /* ignore */ }
  }

  async function summarizeDoc(text: string) {
    setLlmLoading(true);
    try {
      const r = await api<{ result: string }>('/api/llm/ask', { method: 'POST', body: JSON.stringify({ question: 'Resuma o texto fornecido de forma didatica.', context: text }) });
      setLlmResult(r.result);
    } catch { setLlmResult('Erro ao resumir.'); } finally { setLlmLoading(false); }
  }

  const mm = String(Math.floor(secondsLeft / 60)).padStart(2, '0');
  const ss = String(secondsLeft % 60).padStart(2, '0');
  const completenessById = new Map(completeness.map((c) => [c.id, c]));
  const completeCount = completeness.filter((c) => c.complete).length;

  return (
    <div>
      <div className="card">
        <h2>Página de Estudos</h2>
        <div className="add-row" style={{ flexWrap: 'wrap' }}>
          {(['questions','summaries','flashcards','exercises','documents','pomodoro','notes'] as const).map((t) => (
            <button key={t} onClick={() => setTab(t)} style={{ fontWeight: tab === t ? 'bold' : 'normal' }}>{t}</button>
          ))}
        </div>
      </div>

      {tab === 'questions' && (
        <div className="card">
          <h2>Prática de Questões</h2>
          <div className="add-row" style={{ alignItems: 'center', flexWrap: 'wrap' }}>
            <label>Tópico:
              <select value={filterTopicId === null ? '' : String(filterTopicId)} onChange={(e) => { const v = e.target.value; setFilterTopicId(v === '' ? null : Number(v)); }}>
                <option value="">Todos</option>
                {topics.map((t) => <option key={t.id} value={t.id}>{t.name}</option>)}
              </select>
            </label>
            <label style={{ display: 'flex', alignItems: 'center', gap: '.35rem' }}>
              <input type="checkbox" checked={onlyWrong} onChange={(e) => setOnlyWrong(e.target.checked)} /> Apenas erradas
            </label>
            <label>Dificuldade:
              <select value={filterDifficulty} onChange={(e) => setFilterDifficulty(e.target.value)}>
                <option value="">Todas</option>
                <option value="EASY">Fácil</option>
                <option value="MEDIUM">Médio</option>
                <option value="HARD">Difícil</option>
              </select>
            </label>
            <span className="status">Pontuação: {score}/{total}</span>
            <button onClick={resetPractice}>Reiniciar</button>
          </div>
          {metrics && (
            <div className="add-row" style={{ flexWrap: 'wrap', marginTop: '.5rem' }}>
              <span className="status">Questões: {metrics.totalQuestions}</span>
              <span className="status">Respondidas: {metrics.answeredQuestions}</span>
              <span className="status">Acertos: {metrics.correctAnswers}</span>
              <span className="status">Precisão: {metrics.accuracyPercent.toFixed(1)}%</span>
            </div>
          )}
          {loading && <p className="status">Carregando...</p>}
          {question ? (
            <div style={{ marginTop: '1rem' }}>
              <p><strong>{question.topic?.name || question.category || 'Geral'}</strong> — {question.text}</p>
              <ul style={{ listStyle: 'none', padding: 0 }}>
                {question.options.map((opt, idx) => (
                  <li key={idx} style={{ margin: '.35rem 0' }}>
                    <label style={{ cursor: 'pointer' }}>
                      <input type="radio" name="opt" checked={selected === idx} disabled={checked} onChange={() => setSelected(idx)} />
                      {' '}{opt}
                    </label>
                  </li>
                ))}
              </ul>
              {!checked ? (
                <button onClick={checkAnswer} disabled={selected === null}>Verificar</button>
              ) : (
                <div>
                  <p className="status" style={{ color: result?.correct ? '#22c55e' : '#ef4444' }}>{result?.correct ? 'Correto!' : 'Errado.'}</p>
                  {result && <p className="status">Resposta correta: {question.options[result.correctAnswer]} — {result.explanation}</p>}
                  {currentIndex + 1 < quiz.length && <button onClick={nextQuestion}>Próxima</button>}
                </div>
              )}
            </div>
          ) : <p className="status">Sem questões para este filtro.</p>}
        </div>
      )}

      {tab === 'summaries' && (
        <div className="card">
          <h2>Resumos de Conteúdo</h2>
          <div className="add-row" style={{ flexWrap: 'wrap' }}>
            <span className="status">Completos (CCS): {completeCount}/{completeness.length}</span>
            <button onClick={() => enrichAll()} disabled={enriching}>{enriching ? 'Enriquecendo...' : 'Enriquecer todos'}</button>
            <button onClick={() => enrichAll(true)} disabled={enriching}>Reprocessar</button>
            {enrichError && <span className="status" style={{ color: '#f87171' }}>{enrichError}</span>}
          </div>
          <div className="add-row" style={{ alignItems: 'flex-start', flexWrap: 'wrap' }}>
            <ul style={{ listStyle: 'none', padding: 0, margin: 0, minWidth: 220 }}>
              {summaries.map((s) => {
                const c = completenessById.get(s.id);
                return (
                  <li key={s.id} style={{ margin: '.25rem 0', display: 'flex', gap: '.35rem', alignItems: 'center' }}>
                    <button onClick={() => { setSummaryId(s.id); setTab('documents'); setDocText(s.content || ''); setSelectedDocTitle(s.title); }} style={{ textAlign: 'left', flex: 1 }}>{s.topic?.name || 'Geral'} — {s.title}</button>
                    <span
                      className={`ccs-badge ${c?.complete ? 'ok' : 'warn'}`}
                      title={c ? (c.complete ? 'Sumário completo (CCS)' : `Seções: ${c.sections}. Faltam: ${c.missingSections.join(', ') || 'nenhuma'}`) : 'Completude não carregada'}
                    >
                      {c ? (c.complete ? 'CCS' : `${c.sections}/8`) : '...'}
                    </span>
                    <button className="del" onClick={() => deleteSummary(s.id)}>✕</button>
                  </li>
                );
              })}
            </ul>
            <div style={{ flex: 1, minWidth: 260 }}>
              {summary && (
                <>
                  <h3>{summary.title}</h3>
                  <div className="add-row" style={{ marginTop: 0 }}>
                    <button onClick={() => enrichSummary(summary.id)} disabled={enriching}>{enriching ? 'Enriquecendo...' : 'Enriquecer'}</button>
                    {(() => {
                      const c = completenessById.get(summary.id);
                      return c ? (
                        <span className={`ccs-badge ${c.complete ? 'ok' : 'warn'}`}>
                          {c.complete ? 'CCS completo' : `${c.sections}/8 seções`}
                        </span>
                      ) : null;
                    })()}
                  </div>
                  <p className="status" style={{ whiteSpace: 'pre-wrap' }}>{summary.content}</p>
                </>
              )}
            </div>
          </div>
          <div className="add-row" style={{ marginTop: '1rem', flexWrap: 'wrap' }}>
            <input value={newSummaryTitle} onChange={(e) => setNewSummaryTitle(e.target.value)} placeholder="Título do resumo" />
            <textarea value={newSummaryContent} onChange={(e) => setNewSummaryContent(e.target.value)} placeholder="Conteúdo" rows={3} style={{ width: '100%' }} />
            <button onClick={createSummary}>Adicionar resumo</button>
          </div>
        </div>
      )}

      {tab === 'flashcards' && (
        <div className="card">
          <h2>Flashcards</h2>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill,minmax(200px,1fr))', gap: '.5rem' }}>
            {flashcards.map((f) => (
              <div key={f.id} className="card" style={{ margin: 0, cursor: 'pointer' }} onClick={() => setFlipped((p) => ({ ...p, [f.id]: !p[f.id] }))}>
                <p className="status" style={{ fontWeight: 'bold' }}>{flipped[f.id] ? (f.back || '') : f.front}</p>
                <p className="status" style={{ fontSize: '.75rem' }}>{f.topic?.name || ''}</p>
                <button className="del" onClick={(e) => { e.stopPropagation(); deleteFlashcard(f.id); }}>✕</button>
              </div>
            ))}
          </div>
          <div className="add-row" style={{ marginTop: '1rem', flexWrap: 'wrap' }}>
            <input value={newFront} onChange={(e) => setNewFront(e.target.value)} placeholder="Frente" />
            <input value={newBack} onChange={(e) => setNewBack(e.target.value)} placeholder="Verso" />
            <button onClick={createFlashcard}>Adicionar</button>
          </div>
        </div>
      )}

      {tab === 'exercises' && (
        <div className="card">
          <h2>Exercícios</h2>
          <ul className="checklist">
            {exercises.map((e) => (
              <li key={e.id}>
                <span className="label">{e.title}</span>
                <span className="status" style={{ marginLeft: '.5rem' }}>{e.difficulty || 'MEDIUM'}</span>
                {e.description && <p className="status" style={{ width: '100%' }}>{e.description}</p>}
              </li>
            ))}
          </ul>
          {exercises.length === 0 && <p className="status">Sem exercícios.</p>}
        </div>
      )}

      {tab === 'documents' && (
        <div className="card">
          <h2>Documentos</h2>
          <div className="add-row">
            <input type="file" accept=".pdf,.md,.txt,.text" onChange={uploadDocument} disabled={uploading} />
            {uploading && <span className="status">Enviando...</span>}
          </div>
          <ul className="checklist">
            {documents.map((d) => (
              <li key={d.id}>
                <span className="label">{d.filename}</span>
                <span className="status" style={{ marginLeft: '.5rem' }}>{d.contentType}</span>
                <button onClick={() => viewDocText(d.id)}>Ver texto</button>
                <button onClick={() => summarizeDoc(docText || d.extractedText || '')} disabled={!docText && !d.extractedText}>Resumir</button>
                <button className="del" onClick={() => deleteDocument(d.id)}>✕</button>
              </li>
            ))}
          </ul>
          {selectedDocTitle && <h3>{selectedDocTitle}</h3>}
          {docText && <pre style={{ whiteSpace: 'pre-wrap', maxHeight: 300, overflow: 'auto' }}>{docText}</pre>}
        </div>
      )}

      {tab === 'pomodoro' && (
        <div className="card">
          <h2>Pomodoro</h2>
          <div className="add-row" style={{ alignItems: 'center', flexWrap: 'wrap' }}>
            <label>Foco (min): <input type="number" value={focusMin} onChange={(e) => setFocusMin(Number(e.target.value))} style={{ width: 60 }} /></label>
            <label>Pausa (min): <input type="number" value={breakMin} onChange={(e) => setBreakMin(Number(e.target.value))} style={{ width: 60 }} /></label>
          </div>
          <p className="status" style={{ fontSize: '2rem', textAlign: 'center' }}>{isBreak ? 'Pausa' : 'Foco'} — {mm}:{ss}</p>
          <div className="add-row" style={{ justifyContent: 'center' }}>
            {!running ? <button onClick={startPomodoro}>Iniciar</button> : <button onClick={stopPomodoro}>Pausar</button>}
            <button onClick={resetPomodoro}>Resetar</button>
          </div>
          <h3>Sessões registradas</h3>
          <ul className="checklist">
            {sessions.map((s) => (
              <li key={s.id}><span className="label">{s.type} — {s.durationMinutes ?? 0} min {s.topic?.name ? `(${s.topic.name})` : ''}</span></li>
            ))}
          </ul>
        </div>
      )}

      {tab === 'notes' && (
        <div className="card">
          <h2>Anotações (Feynman)</h2>
          <ul className="checklist">
            {notes.map((n) => (
              <li key={n.id}>
                <span className="label">{n.title}</span>
                <button className="del" onClick={() => deleteNote(n.id)}>✕</button>
                <p className="status" style={{ width: '100%' }}>{n.content}</p>
              </li>
            ))}
          </ul>
          <div className="add-row" style={{ flexWrap: 'wrap' }}>
            <input value={newNoteTitle} onChange={(e) => setNewNoteTitle(e.target.value)} placeholder="Título" />
            <textarea value={newNoteContent} onChange={(e) => setNewNoteContent(e.target.value)} placeholder="Explique com suas palavras..." rows={4} style={{ width: '100%' }} />
            <button onClick={createNote}>Adicionar anotação</button>
          </div>
        </div>
      )}

      <div className="card">
        <h2>Assistente LLM Local {llmStatus === null ? '' : (llmStatus ? '(online)' : '(offline)')}</h2>
        <textarea value={llmText} onChange={(e) => setLlmText(e.target.value)} placeholder="Cole texto/contexto para duvidas especificas..." rows={6} style={{ width: '100%' }} />
        <div className="add-row" style={{ marginTop: '.5rem' }}>
          <input value={llmQuestion} onChange={(e) => setLlmQuestion(e.target.value)} placeholder="Sua pergunta..." style={{ flex: 1 }} />
          <button disabled={llmLoading} onClick={async () => { setLlmLoading(true); try { const r = await api<{ result: string }>('/api/llm/ask', { method: 'POST', body: JSON.stringify({ question: llmQuestion || 'Explique o contexto.', context: llmText }) }); setLlmResult(r.result); } catch { setLlmResult('Erro ao perguntar.'); } finally { setLlmLoading(false); } }}>Perguntar</button>
        </div>
        {llmLoading && <p className="status">Processando...</p>}
        {llmResult && <pre style={{ whiteSpace: 'pre-wrap' }}>{llmResult}</pre>}
      </div>
    </div>
  );
}
