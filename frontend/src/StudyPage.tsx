import { useEffect, useRef, useState } from 'react';
import { api } from './api';
import Badge from './components/Badge';
import Button from './components/Button';
import Card from './components/Card';
import EmptyState from './components/EmptyState';
import Modal from './components/Modal';
import RoadmapView from './RoadmapView';
import PaginatedText from './components/PaginatedText';
import StudyTaskList, { type StudyPlanPayload, type StudyTask } from './components/StudyTaskList';
import Tabs from './components/Tabs';
import { IconPlus, IconX } from './components/icons';

interface Topic {
  id: number;
  name: string;
  color?: string;
}
interface Question {
  id: number;
  text: string;
  options: string[];
  correctAnswer: number;
  explanation?: string;
  category?: string;
  difficulty?: string;
  topic?: { id: number; name: string } | null;
}
interface Exercise {
  id: number;
  title: string;
  description?: string;
  difficulty?: string;
  topic?: { id: number; name: string } | null;
}
interface AnswerResult {
  correct: boolean;
  chosen: number;
  correctAnswer: number;
  explanation: string;
}
interface SearchHit {
  id: number;
  title?: string;
  name?: string;
  text?: string;
  front?: string;
  back?: string;
  description?: string;
  topicId?: number | null;
  topicName?: string | null;
  difficulty?: string | null;
  sourceUrl?: string | null;
  docsUrl?: string | null;
  summaryId?: number | null;
  roadmapSlug?: string | null;
}
interface SearchResults {
  topics: SearchHit[];
  summaries: SearchHit[];
  nodes: SearchHit[];
  questions: SearchHit[];
  flashcards: SearchHit[];
  exercises: SearchHit[];
  hasMore?: boolean;
}
interface QuizLoadOptions {
  topicId?: number | null;
  difficulty?: string;
  onlyWrong?: boolean;
  targetId?: number | null;
}
interface TopicMetrics {
  topicId: number | null;
  topicName: string;
  totalQuestions: number;
  answeredQuestions: number;
  correctAnswers: number;
  accuracyPercent: number;
}
interface QuestionMetrics {
  totalQuestions: number;
  answeredQuestions: number;
  correctAnswers: number;
  accuracyPercent: number;
  byTopic: TopicMetrics[];
}
interface Summary {
  id: number;
  title: string;
  content?: string;
  sourceUrl?: string;
  topic?: { id: number; name: string } | null;
}
interface SummaryCompleteness {
  id: number;
  topicId: number | null;
  topicName: string;
  title: string;
  sections: number;
  charCount: number;
  complete: boolean;
  missingSections: string[];
}
interface Flashcard {
  id: number;
  front: string;
  back?: string;
  topic?: { id: number; name: string } | null;
}
interface StudyDocument {
  id: number;
  filename: string;
  contentType?: string;
  extractedText?: string;
  topic?: { id: number; name: string } | null;
}
interface StudyNote {
  id: number;
  title: string;
  content?: string;
  topic?: { id: number; name: string } | null;
}
interface StudySession {
  id: number;
  durationMinutes?: number;
  type: string;
  topic?: { id: number; name: string } | null;
}
interface ReadingProgress {
  summaryId: number;
  currentPage: number;
  totalPages: number;
  status: string;
  done: boolean;
  percent: number;
}

export type StudyTab =
  | 'today'
  | 'questions'
  | 'roadmaps'
  | 'summaries'
  | 'flashcards'
  | 'exercises'
  | 'documents'
  | 'pomodoro'
  | 'notes';

const TABS = [
  { id: 'today', label: 'Hoje' },
  { id: 'questions', label: 'Questões' },
  { id: 'roadmaps', label: 'Roadmap' },
  { id: 'summaries', label: 'Resumos' },
  { id: 'flashcards', label: 'Flashcards' },
  { id: 'exercises', label: 'Exercícios' },
  { id: 'documents', label: 'Documentos' },
  { id: 'pomodoro', label: 'Pomodoro' },
  { id: 'notes', label: 'Anotações' },
] as const satisfies readonly { id: StudyTab; label: string }[];

export default function StudyPage({ initialTab }: { initialTab?: StudyTab }) {
  const [tab, setTab] = useState<StudyTab>(initialTab ?? 'questions');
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
  const [viewerOpen, setViewerOpen] = useState(false);
  const [viewerDocsUrl, setViewerDocsUrl] = useState('');
  const [viewerSummaryId, setViewerSummaryId] = useState<number | null>(null);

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

  // search (I/K5)
  const [searchQ, setSearchQ] = useState('');
  const [searchType, setSearchType] = useState('');
  const [searchTopicId, setSearchTopicId] = useState<number | null>(null);
  const [searchDifficulty, setSearchDifficulty] = useState('');
  const [searchRoadmapSlug, setSearchRoadmapSlug] = useState('');
  const [searching, setSearching] = useState(false);
  const [searchError, setSearchError] = useState<string | null>(null);
  const [searchHint, setSearchHint] = useState<string | null>(null);
  const [highlightId, setHighlightId] = useState<number | null>(null);
  const searchSeq = useRef(0);
  // Quando a busca ja carrega o quiz com filtros explicitos, o efeito dos filtros nao deve repetir a carga.
  const skipNextFilterLoad = useRef(false);
  const [searchRes, setSearchRes] = useState<SearchResults|null>(null);

  // J - plano do dia / progresso
  const [planToday, setPlanToday] = useState<StudyPlanPayload | null>(null);
  const [planRoadmaps, setPlanRoadmaps] = useState<{slug:string; title:string}[]>([]);
  const [planLoading, setPlanLoading] = useState(false);
  const [planError, setPlanError] = useState<string | null>(null);
  const [reading, setReading] = useState<Record<number, ReadingProgress>>({});
  const [completedExercises, setCompletedExercises] = useState<Set<number>>(new Set());

  const question: Question | undefined = quiz[currentIndex];
  const summary = summaries.find((s) => s.id === summaryId) ?? summaries[0];

  async function loadTopics() {
    try {
      setTopics(await api<Topic[]>('/api/topics'));
    } catch {
      /* ignore */
    }
  }
  async function loadQuiz(options?: QuizLoadOptions) {
    setLoading(true);
    try {
      const topicId = options?.topicId !== undefined ? options.topicId : filterTopicId;
      const difficulty = options?.difficulty !== undefined ? options.difficulty : filterDifficulty;
      const wrongOnly = options?.onlyWrong !== undefined ? options.onlyWrong : onlyWrong;
      const targetId = options?.targetId !== undefined ? options.targetId : null;
      const params = new URLSearchParams();
      if (topicId !== null) params.set('topicId', String(topicId));
      if (wrongOnly) params.set('onlyWrong', 'true');
      const qs = params.toString();
      const data = await api<Question[]>(`/api/questions/quiz${qs ? '?' + qs : ''}`);
      const filtered = difficulty
        ? data.filter(
            (q) => (q.difficulty || 'MEDIUM').toUpperCase() === difficulty.toUpperCase()
          )
        : data;
      setQuiz(filtered);
      const targetIdx = targetId === null ? -1 : filtered.findIndex((q) => q.id === targetId);
      setCurrentIndex(targetIdx >= 0 ? targetIdx : 0);
      setSelected(null);
      setChecked(false);
      setResult(null);
      setScore(0);
      setTotal(0);
    } catch {
      setQuiz([]);
    } finally {
      setLoading(false);
    }
  }
  async function loadMetrics() {
    try {
      setMetrics(await api<QuestionMetrics>('/api/metrics'));
    } catch {
      /* ignore */
    }
  }
  async function loadSummaries() {
    try {
      const data = await api<Summary[]>('/api/summaries');
      setSummaries(data);
      if (data.length === 0) {
        setSummaryId(null);
        return;
      }
      if (summaryId === null || !data.some((s) => s.id === summaryId)) setSummaryId(data[0].id);
    } catch {
      /* ignore */
    }
  }
  async function loadCompleteness() {
    try {
      setCompleteness(await api<SummaryCompleteness[]>('/api/content/completeness'));
    } catch {
      /* ignore */
    }
  }
  async function loadFlashcards() {
    try {
      setFlashcards(await api<Flashcard[]>('/api/flashcards'));
    } catch {
      /* ignore */
    }
  }
  async function loadExercises() {
    try {
      setExercises(await api<Exercise[]>('/api/exercises'));
    } catch {
      /* ignore */
    }
  }
  async function loadDocuments() {
    try {
      setDocuments(await api<StudyDocument[]>('/api/documents'));
    } catch {
      /* ignore */
    }
  }
  async function loadNotes() {
    try {
      setNotes(await api<StudyNote[]>('/api/notes'));
    } catch {
      /* ignore */
    }
  }
  async function loadSessions() {
    try {
      setSessions(await api<StudySession[]>('/api/study-sessions'));
    } catch {
      /* ignore */
    }
  }
  async function loadPlanRoadmaps() {
    try {
      const data = await api<{slug:string; title:string}[]>('/api/study-plan/roadmaps');
      setPlanRoadmaps(Array.isArray(data) ? data : []);
    } catch {
      setPlanRoadmaps([]);
    }
  }
  async function loadPlanToday(slug?: string) {
    setPlanLoading(true);
    setPlanError(null);
    try {
      const qs = slug ? `?slug=${encodeURIComponent(slug)}` : '';
      const data = await api<StudyPlanPayload & { error?: string }>(`/api/study-plan/today${qs}`);
      if (!data || typeof data !== 'object') {
        throw new Error('Resposta invalida do servidor');
      }
      setPlanToday({ ...data, tasks: Array.isArray((data as any).tasks) ? (data as any).tasks : [] });
      if ((data as any).error) {
        setPlanError(String((data as any).error));
      }
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Falha ao gerar o plano do dia';
      setPlanError(msg);
    } finally {
      setPlanLoading(false);
    }
  }
  async function loadReadingProgress() {
    try {
      const data = await api<ReadingProgress[]>('/api/reading-progress');
      const map: Record<number, ReadingProgress> = {};
      for (const rp of data) map[rp.summaryId] = rp;
      setReading(map);
    } catch {
      /* ignore */
    }
  }
  async function loadExerciseCompletions() {
    try {
      const ids = await api<number[]>('/api/exercises/completions');
      setCompletedExercises(new Set(ids));
    } catch {
      /* ignore */
    }
  }

  useEffect(() => {
    loadTopics();
    loadQuiz();
    loadMetrics();
    loadSummaries();
    loadCompleteness();
    loadFlashcards();
    loadDocuments();
    loadNotes();
    loadSessions();
    loadExercises();
    loadPlanRoadmaps();
    loadPlanToday();
    loadReadingProgress();
    loadExerciseCompletions();
    try {
      api<{ enabled: boolean }>('/api/llm/status')
        .then((r) => setLlmStatus(r.enabled))
        .catch(() => setLlmStatus(null));
    } catch {
      /* ignore */
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);
  useEffect(() => {
    if (skipNextFilterLoad.current) {
      skipNextFilterLoad.current = false;
      return;
    }
    loadQuiz();
    /* eslint-disable-next-line */
  }, [filterTopicId, onlyWrong, filterDifficulty]);

  // Destaca e rola até o item aberto a partir da busca/plano do dia.
  // Tenta por alguns frames porque a lista pode chegar depois do request.
  useEffect(() => {
    if (highlightId === null) return;
    let attempts = 0;
    let frame = 0;
    const tryHighlight = () => {
      const el = document.querySelector(`[data-study-id="${highlightId}"]`);
      if (el) {
        el.classList.add('is-highlighted');
        el.scrollIntoView({ block: 'center', behavior: 'smooth' });
        return;
      }
      if (attempts++ < 20) frame = window.requestAnimationFrame(tryHighlight);
    };
    tryHighlight();
    const timer = window.setTimeout(() => setHighlightId(null), 4000);
    return () => {
      window.cancelAnimationFrame(frame);
      window.clearTimeout(timer);
    };
  }, [highlightId, tab]);

  // pomodoro timer
  useEffect(() => {
    if (!running) return;
    const id = setInterval(() => {
      setSecondsLeft((s) => {
        if (s <= 1) {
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
      await api('/api/study-sessions', {
        method: 'POST',
        body: JSON.stringify({
          durationMinutes: dur,
          type,
          startTime: new Date(Date.now() - dur * 60000).toISOString().slice(0, 19),
          endTime: new Date().toISOString().slice(0, 19),
        }),
      });
      await loadSessions();
    } catch {
      /* ignore */
    }
    if (isBreak) {
      setIsBreak(false);
      setSecondsLeft(focusMin * 60);
    } else {
      setIsBreak(true);
      setSecondsLeft(breakMin * 60);
    }
  }

  function startPomodoro() {
    setSecondsLeft((isBreak ? breakMin : focusMin) * 60);
    setRunning(true);
  }
  function stopPomodoro() {
    setRunning(false);
  }
  function resetPomodoro() {
    setRunning(false);
    setIsBreak(false);
    setSecondsLeft(focusMin * 60);
  }

  async function checkAnswer() {
    if (selected === null || !question) return;
    try {
      const r = await api<AnswerResult>(`/api/questions/${question.id}/answer`, {
        method: 'POST',
        body: JSON.stringify({ chosen: selected }),
      });
      setChecked(true);
      setTotal((t) => t + 1);
      if (r.correct) setScore((s) => s + 1);
      setResult(r);
      await loadMetrics();
      await loadPlanToday(planToday?.roadmapSlug);
    } catch {
      /* ignore */
    }
  }
  function nextQuestion() {
    if (currentIndex + 1 < quiz.length) {
      setCurrentIndex((i) => i + 1);
      setSelected(null);
      setChecked(false);
      setResult(null);
    }
  }
  function resetPractice() {
    setCurrentIndex(0);
    setSelected(null);
    setChecked(false);
    setResult(null);
    setScore(0);
    setTotal(0);
  }

  async function createSummary() {
    const title = newSummaryTitle.trim();
    if (!title) return;
    try {
      await api('/api/summaries', {
        method: 'POST',
        body: JSON.stringify({ title, content: newSummaryContent }),
      });
      setNewSummaryTitle('');
      setNewSummaryContent('');
      await loadSummaries();
      await loadCompleteness();
    } catch {
      /* ignore */
    }
  }
  async function deleteSummary(id: number) {
    try {
      await api(`/api/summaries/${id}`, { method: 'DELETE' });
      if (summaryId === id) {
        setSummaryId(null);
        setDocText('');
        setSelectedDocTitle('');
      }
      await loadSummaries();
      await loadCompleteness();
    } catch {
      /* ignore */
    }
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
    } finally {
      setEnriching(false);
    }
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
    } finally {
      setEnriching(false);
    }
  }

  async function createFlashcard() {
    const front = newFront.trim();
    if (!front) return;
    try {
      await api('/api/flashcards', {
        method: 'POST',
        body: JSON.stringify({ front, back: newBack }),
      });
      setNewFront('');
      setNewBack('');
      await loadFlashcards();
    } catch {
      /* ignore */
    }
  }
  async function deleteFlashcard(id: number) {
    try {
      await api(`/api/flashcards/${id}`, { method: 'DELETE' });
      await loadFlashcards();
    } catch {
      /* ignore */
    }
  }

  async function uploadDocument(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    try {
      const fd = new FormData();
      fd.append('file', file);
      const res = await fetch('/api/documents/upload', { method: 'POST', body: fd });
      if (!res.ok) throw new Error('upload failed');
      await loadDocuments();
    } catch {
      /* ignore */
    } finally {
      setUploading(false);
      e.target.value = '';
    }
  }
  function openViewer(text: string, title: string) {
    setDocText(text);
    setSelectedDocTitle(title);
    setViewerDocsUrl('');
    setViewerSummaryId(null);
    setViewerOpen(true);
  }
  async function viewDocText(id: number) {
    try {
      const r = await api<{ text: string }>(`/api/documents/${id}/text`);
      const d = documents.find((x) => x.id === id);
      openViewer(r.text, d?.filename || '');
    } catch {
      setDocText('');
      setSelectedDocTitle('');
    }
  }
  async function openSummaryReader(summaryId: number, title: string, docsUrl?: string) {
    setViewerSummaryId(summaryId);
    try {
      const rp = await api<ReadingProgress>(`/api/reading-progress/${summaryId}`);
      setReading((prev) => ({ ...prev, [summaryId]: rp }));
    } catch {
      /* progresso indisponivel: leitor abre na pagina 1 */
    }
    try {
      const s = await api<Summary>(`/api/summaries/${summaryId}`);
      const content = s.content && s.content.trim().length > 0
        ? s.content
        : 'Conteudo em preparacao para este topico.';
      setDocText(content);
      setSelectedDocTitle(title || s.title);
      setViewerDocsUrl(docsUrl || s.sourceUrl || '');
    } catch {
      // resumo deletado/orfao ou erro de rede: nao quebrar o leitor
      setDocText('Conteudo em preparacao para este topico.');
      setSelectedDocTitle(title);
      setViewerDocsUrl(docsUrl || '');
    }
    setViewerOpen(true);
  }
  function textForDocument(d: StudyDocument): string {
    return selectedDocTitle === d.filename ? docText : d.extractedText || '';
  }
  async function deleteDocument(id: number) {
    const target = documents.find((x) => x.id === id);
    try {
      await api(`/api/documents/${id}`, { method: 'DELETE' });
      await loadDocuments();
      if (target && selectedDocTitle === target.filename) {
        setDocText('');
        setSelectedDocTitle('');
        setViewerOpen(false);
      }
    } catch {
      /* ignore */
    }
  }

  async function createNote() {
    const title = newNoteTitle.trim();
    if (!title) return;
    try {
      await api('/api/notes', {
        method: 'POST',
        body: JSON.stringify({ title, content: newNoteContent }),
      });
      setNewNoteTitle('');
      setNewNoteContent('');
      await loadNotes();
    } catch {
      /* ignore */
    }
  }
  async function deleteNote(id: number) {
    try {
      await api(`/api/notes/${id}`, { method: 'DELETE' });
      await loadNotes();
    } catch {
      /* ignore */
    }
  }

  async function summarizeDoc(text: string) {
    setLlmLoading(true);
    try {
      const r = await api<{ result: string }>('/api/llm/ask', {
        method: 'POST',
        body: JSON.stringify({
          question: 'Resuma o texto fornecido de forma didatica.',
          context: text,
        }),
      });
      setLlmResult(r.result);
    } catch {
      setLlmResult('Erro ao resumir.');
    } finally {
      setLlmLoading(false);
    }
  }

  const mm = String(Math.floor(secondsLeft / 60)).padStart(2, '0');
  const ss = String(secondsLeft % 60).padStart(2, '0');
  async function runSearch() {
    const q = searchQ.trim();
    if (q.length < 2) {
      setSearchRes(null);
      setSearchError(null);
      setSearchHint('Digite ao menos 2 caracteres para buscar.');
      return;
    }
    const seq = ++searchSeq.current;
    setSearching(true);
    setSearchError(null);
    setSearchHint(null);
    try {
      const params = new URLSearchParams({ q });
      if (searchType) params.set('type', searchType);
      if (searchTopicId !== null) params.set('topicId', String(searchTopicId));
      if (searchDifficulty) params.set('difficulty', searchDifficulty);
      if (searchRoadmapSlug) params.set('roadmapSlug', searchRoadmapSlug);
      const r = await api<SearchResults>(`/api/search?${params.toString()}`);
      if (seq !== searchSeq.current) return;
      setSearchRes({
        topics: r.topics || [], summaries: r.summaries || [], nodes: r.nodes || [],
        questions: r.questions || [], flashcards: r.flashcards || [], exercises: r.exercises || [],
        hasMore: r.hasMore === true,
      });
    } catch {
      if (seq !== searchSeq.current) return;
      setSearchRes(null);
      setSearchError('Não foi possível concluir a busca. Tente novamente.');
    } finally {
      if (seq === searchSeq.current) setSearching(false);
    }
  }

  function openQuestionFromSearch(hit: SearchHit) {
    const topicId = hit.topicId ?? null;
    const difficulty = hit.difficulty || '';
    // Se os filtros mudarem, o efeito dispararia e redefiniria o indice para 0.
    if (topicId !== filterTopicId || difficulty !== filterDifficulty || onlyWrong) {
      skipNextFilterLoad.current = true;
    }
    setFilterTopicId(topicId);
    setFilterDifficulty(difficulty);
    setOnlyWrong(false);
    setHighlightId(hit.id);
    setTab('questions');
    void loadQuiz({ topicId, difficulty, onlyWrong: false, targetId: hit.id });
  }

  function openFromSearch(tabName: StudyTab, hit: SearchHit) {
    setHighlightId(hit.id);
    setTab(tabName);
  }

  function exportProgress() {
    const payload = {
      exportedAt: new Date().toISOString(),
      roadmapSlug: 'backend',
      summaries: summaries.map(s => ({ id: s.id, title: s.title, topic: s.topic?.name ?? null })),
      notes: notes.map(n => ({ id: n.id, title: n.title, content: n.content })),
      flashcards: flashcards.map(f => ({ id: f.id, front: f.front, back: f.back, topic: f.topic?.name ?? null })),
      sessions: sessions.map(s => ({ id: s.id, type: s.type, durationMinutes: s.durationMinutes, topic: s.topic?.name ?? null })),
    };
    const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = `studynotify-backup-${new Date().toISOString().slice(0,10)}.json`;
    a.click();
    URL.revokeObjectURL(a.href);
  }

  async function refreshPlan() {
    await loadPlanToday(planToday?.roadmapSlug);
    await loadReadingProgress();
    await loadExerciseCompletions();
  }

  async function saveReadingPage(page: number) {
    const id = viewerSummaryId;
    if (!id) return;
    try {
      const rp = await api<ReadingProgress>(`/api/reading-progress/${id}`, {
        method: 'POST',
        body: JSON.stringify({ page }),
      });
      setReading((prev) => ({ ...prev, [id]: rp }));
      await loadPlanToday(planToday?.roadmapSlug);
    } catch {
      /* ignore */
    }
  }

  async function completeReading() {
    const id = viewerSummaryId;
    if (!id) return;
    try {
      const rp = await api<ReadingProgress>(`/api/reading-progress/${id}/complete`, { method: 'POST' });
      setReading((prev) => ({ ...prev, [id]: rp }));
      await loadPlanToday(planToday?.roadmapSlug);
    } catch {
      /* ignore */
    }
  }

  async function handleTaskAction(task: StudyTask) {
    switch (task.type) {
      case 'READ_CONTENT':
        if (task.summaryId) {
          await openSummaryReader(task.summaryId, planToday?.nextNode?.title || 'Resumo', planToday?.pack?.docsUrl || undefined);
        } else {
          setTab('summaries');
        }
        break;
      case 'ANSWER_QUESTIONS':
        setFilterTopicId(task.topicId ?? null);
        setOnlyWrong(false);
        setTab('questions');
        break;
      case 'DO_EXERCISE':
        if (task.exerciseId) setHighlightId(task.exerciseId);
        setTab('exercises');
        break;
      case 'REVIEW_FLASHCARDS':
        setTab('flashcards');
        try {
          const params = task.topicId ? `?topicId=${task.topicId}` : '';
          const due = await api<Flashcard[]>(`/api/flashcards/due${params}`);
          setFlashcards(due.length > 0 ? due : await api<Flashcard[]>(task.topicId ? `/api/flashcards?topicId=${task.topicId}` : '/api/flashcards'));
        } catch {
          /* ignore */
        }
        break;
      case 'COMPLETE_NODE': {
        // A conclusao do no e feita pelo backend somente com conteudo real e
        // todas as tarefas/gates atendidos; nunca por atalho manual (Etapa L1).
        setPlanError(null);
        await refreshPlan();
        if (planToday?.pack && planToday.pack.ready === false) {
          setPlanError('No em preparacao: conclua a curadoria do conteudo antes de concluir.');
        }
        break;
      }
      default:
        break;
    }
  }

  async function planAction(endpoint: string, body: Record<string, unknown>) {
    setPlanLoading(true);
    setPlanError(null);
    try {
      const data = await api<StudyPlanPayload & { error?: string }>(endpoint, {
        method: 'POST',
        body: JSON.stringify(body),
      });
      setPlanToday({ ...data, tasks: Array.isArray((data as any).tasks) ? (data as any).tasks : [] });
      if ((data as any).error) setPlanError(String((data as any).error));
    } catch (err) {
      setPlanError(err instanceof Error ? err.message : 'Falha ao atualizar o plano do dia');
      await loadPlanToday(planToday?.roadmapSlug);
    } finally {
      setPlanLoading(false);
    }
  }

  async function selectStudyNode(nodeId: number) {
    await planAction('/api/study-plan/select-node', {
      slug: planToday?.roadmapSlug,
      nodeId,
    });
  }

  async function adjustTask(task: StudyTask, delta: number) {
    try {
      await api(`/api/study-plan/tasks/${task.id}/progress`, {
        method: 'POST',
        body: JSON.stringify({ delta }),
      });
      await loadPlanToday(planToday?.roadmapSlug);
    } catch {
      /* ignore */
    }
  }

  async function completeExercise(id: number) {
    try {
      await api(`/api/exercises/${id}/complete`, { method: 'POST' });
      await loadExerciseCompletions();
      await loadPlanToday(planToday?.roadmapSlug);
    } catch {
      /* ignore */
    }
  }

  async function undoExercise(id: number) {
    try {
      await api(`/api/exercises/${id}/complete`, { method: 'DELETE' });
      await loadExerciseCompletions();
      await loadPlanToday(planToday?.roadmapSlug);
    } catch {
      /* ignore */
    }
  }

  const completenessById = new Map(completeness.map((c) => [c.id, c]));
  const completeCount = completeness.filter((c) => c.complete).length;

  return (
    <div className="page-stack">
      <Card>
        <div className="card__head">
          <h2 className="card__title">Página de Estudos</h2>
          <span className="card__subtitle">Escolha um módulo abaixo</span>
        </div>
        <Tabs items={TABS} active={tab} onChange={setTab} label="Módulos de estudo" />
      </Card>

      <Card>
        <div className="card__head">
          <h2 className="card__title">Busca global</h2>
          <div className="form-row" style={{ marginTop: 0 }}>
            <Button variant="secondary" size="sm" onClick={exportProgress}>Exportar progresso</Button>
          </div>
        </div>
        <div className="form-row" style={{ marginTop: 0 }}>
          <input className="input" aria-label="Buscar conteúdo" value={searchQ}
            onChange={(e) => { setSearchQ(e.target.value); setSearchHint(null); }}
            placeholder="Buscar conteúdo: tópicos, resumos, questões, flashcards, exercícios ou nós..."
            onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); runSearch(); } }} />
          <label className="field">
            <span className="field__label">Tipo</span>
            <select className="select" value={searchType} onChange={(e) => setSearchType(e.target.value)}>
              <option value="">Todos</option>
              <option value="topic">Tópico</option>
              <option value="summary">Resumo</option>
              <option value="question">Questão</option>
              <option value="flashcard">Flashcard</option>
              <option value="exercise">Exercício</option>
              <option value="node">Nó do roadmap</option>
            </select>
          </label>
          <label className="field">
            <span className="field__label">Tópico</span>
            <select className="select" value={searchTopicId === null ? '' : String(searchTopicId)}
              onChange={(e) => setSearchTopicId(e.target.value === '' ? null : Number(e.target.value))}>
              <option value="">Todos</option>
              {topics.map((t) => <option key={t.id} value={t.id}>{t.name}</option>)}
            </select>
          </label>
          <label className="field">
            <span className="field__label">Dificuldade</span>
            <select className="select" value={searchDifficulty} onChange={(e) => setSearchDifficulty(e.target.value)}>
              <option value="">Todas</option>
              <option value="EASY">Fácil</option>
              <option value="MEDIUM">Médio</option>
              <option value="HARD">Difícil</option>
            </select>
          </label>
          <label className="field">
            <span className="field__label">Roadmap</span>
            <select className="select" value={searchRoadmapSlug} onChange={(e) => setSearchRoadmapSlug(e.target.value)}>
              <option value="">Todos</option>
              {planRoadmaps.map((r) => <option key={r.slug} value={r.slug}>{r.title}</option>)}
            </select>
          </label>
          <Button onClick={runSearch} disabled={searching}>{searching ? 'Buscando...' : 'Buscar'}</Button>
        </div>
        {searchHint && <p className="status" style={{ marginTop: '0.5rem' }}>{searchHint}</p>}
        {searchError && <p className="status" style={{ marginTop: '0.5rem', color: 'var(--danger, #b42318)' }}>{searchError}</p>}
        {searchRes && (
          <div className="list" aria-live="polite" style={{ marginTop: '0.75rem' }}>
            {searchRes.topics.length > 0 && (
              <div className="search-group">
                <span className="status small">Tópicos ({searchRes.topics.length})</span>
                {searchRes.topics.map((t) => (
                  <div key={`t-${t.id}`} className="list__item">
                    <Badge>Tópico</Badge>
                    <span className="checklist__label">{t.name}</span>
                    <span className="status small">{t.description || ''}</span>
                    <Button variant="secondary" size="sm" aria-label={`Filtrar por tópico: ${t.name}`}
                      onClick={() => { setFilterTopicId(t.id); setSearchTopicId(t.id); setTab('questions'); }}>
                      Praticar
                    </Button>
                  </div>
                ))}
              </div>
            )}
            {searchRes.summaries.length > 0 && (
              <div className="search-group">
                <span className="status small">Resumos ({searchRes.summaries.length})</span>
                {searchRes.summaries.map((s) => (
                  <div key={`s-${s.id}`} className="list__item">
                    <Badge tone="info">Resumo</Badge>
                    <button type="button" className="list__btn" aria-label={`Abrir resumo: ${s.title}`}
                      onClick={() => openSummaryReader(s.id, s.title || '', s.sourceUrl || undefined)}>
                      {s.title}
                    </button>
                    <span className="status small">{s.topicName || ''}</span>
                  </div>
                ))}
              </div>
            )}
            {searchRes.nodes.length > 0 && (
              <div className="search-group">
                <span className="status small">Roadmap ({searchRes.nodes.length})</span>
                {searchRes.nodes.map((n) => (
                  <div key={`n-${n.id}`} className="list__item">
                    <Badge tone="warning">Roadmap</Badge>
                    <span className="checklist__label">{n.title}</span>
                    <span className="status small">{n.roadmapSlug || ''}</span>
                    {n.summaryId ? (
                      <Button variant="secondary" size="sm" aria-label={`Abrir nó: ${n.title}`}
                        onClick={() => openSummaryReader(n.summaryId!, n.title || '', n.docsUrl || undefined)}>
                        Abrir
                      </Button>
                    ) : n.docsUrl ? (
                      <a className="button button--secondary button--sm" href={n.docsUrl}
                        target="_blank" rel="noopener noreferrer" aria-label={`Documentação oficial: ${n.title}`}>
                        Documentação oficial
                      </a>
                    ) : (
                      <span className="status small" title="Sem resumo e sem documentação vinculada">Sem conteúdo vinculado</span>
                    )}
                  </div>
                ))}
              </div>
            )}
            {searchRes.questions.length > 0 && (
              <div className="search-group">
                <span className="status small">Questões ({searchRes.questions.length})</span>
                {searchRes.questions.map((q) => (
                  <div key={`q-${q.id}`} className="list__item">
                    <Badge tone="info">Questão</Badge>
                    <span className="checklist__label">{q.text}</span>
                    <span className="status small">{q.topicName || ''} {q.difficulty || ''}</span>
                    <Button variant="secondary" size="sm" aria-label={`Praticar questão: ${q.text}`}
                      onClick={() => openQuestionFromSearch(q)}>Praticar</Button>
                  </div>
                ))}
              </div>
            )}
            {searchRes.flashcards.length > 0 && (
              <div className="search-group">
                <span className="status small">Flashcards ({searchRes.flashcards.length})</span>
                {searchRes.flashcards.map((f) => (
                  <div key={`f-${f.id}`} className="list__item">
                    <Badge>Flashcard</Badge>
                    <span className="checklist__label">{f.front}</span>
                    <span className="status small">{f.topicName || ''}</span>
                    <Button variant="secondary" size="sm" aria-label={`Revisar flashcard: ${f.front}`}
                      onClick={() => { setFilterTopicId(f.topicId ?? null); openFromSearch('flashcards', f); }}>
                      Revisar
                    </Button>
                  </div>
                ))}
              </div>
            )}
            {searchRes.exercises.length > 0 && (
              <div className="search-group">
                <span className="status small">Exercícios ({searchRes.exercises.length})</span>
                {searchRes.exercises.map((e) => (
                  <div key={`e-${e.id}`} className="list__item">
                    <Badge tone="warning">Exercício</Badge>
                    <span className="checklist__label">{e.title}</span>
                    <span className="status small">{e.topicName || ''} {e.difficulty || ''}</span>
                    <Button variant="secondary" size="sm" aria-label={`Abrir exercício: ${e.title}`}
                      onClick={() => { setFilterTopicId(e.topicId ?? null); openFromSearch('exercises', e); }}>
                      Abrir
                    </Button>
                  </div>
                ))}
              </div>
            )}
            {searchRes.topics.length===0 && searchRes.summaries.length===0 && searchRes.nodes.length===0
              && searchRes.questions.length===0 && searchRes.flashcards.length===0 && searchRes.exercises.length===0 && (
              <EmptyState title="Nenhum resultado" description="Ajuste os filtros ou tente outro termo." />
            )}
            {searchRes.hasMore && (
              <p className="status small">Mostrando até {searchRes.topics.length + searchRes.summaries.length + searchRes.nodes.length + searchRes.questions.length + searchRes.flashcards.length + searchRes.exercises.length} resultados por tipo. Refine a busca para ver mais.</p>
            )}
          </div>
        )}
      </Card>

      {tab === 'today' && (
        planToday ? (
          <>
            {planError && <p className="status" style={{ color: 'var(--danger, #b42318)' }}>Erro ao atualizar: {planError}</p>}
            <StudyTaskList
              plan={planToday}
              loading={planLoading}
              roadmaps={planRoadmaps}
              onSelectRoadmap={(slug) => { loadPlanToday(slug); }}
              onTaskAction={handleTaskAction}
              onAdjust={adjustTask}
              onRefresh={refreshPlan}
              onFinishDay={() => planAction('/api/study-plan/finish-day', { slug: planToday.roadmapSlug })}
              onContinueDay={() => planAction('/api/study-plan/continue', { slug: planToday.roadmapSlug })}
              onSelectNode={selectStudyNode}
              onOpenRoadmap={() => setTab('roadmaps')}
            />
          </>
        ) : (
          <Card>
            <EmptyState
              title={planError ? 'Nao foi possivel gerar o plano do dia' : 'Plano do dia indisponivel'}
              description={planError ?? 'Atualize para gerar o plano de estudo de hoje.'}
            />
            <div className="form-row">
              <Button onClick={() => loadPlanToday()} disabled={planLoading}>
                {planLoading ? 'Gerando...' : 'Gerar plano do dia'}
              </Button>
            </div>
          </Card>
        )
      )}

      {tab === 'questions' && (
        <Card>
          <div className="card__head">
            <h2 className="card__title">Prática de Questões</h2>
            <Badge tone="info">
              Pontuação <strong className="mono">{score}/{total}</strong>
            </Badge>
          </div>

          <div className="form-row" style={{ marginTop: 0 }}>
            <label className="field">
              <span className="field__label">Tópico</span>
              <select
                className="select"
                value={filterTopicId === null ? '' : String(filterTopicId)}
                onChange={(e) => {
                  const v = e.target.value;
                  setFilterTopicId(v === '' ? null : Number(v));
                }}
              >
                <option value="">Todos</option>
                {topics.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.name}
                  </option>
                ))}
              </select>
            </label>
            <label className="check" style={{ alignSelf: 'flex-end' }}>
              <input
                type="checkbox"
                checked={onlyWrong}
                onChange={(e) => setOnlyWrong(e.target.checked)}
              />{' '}
              Apenas erradas
            </label>
            <label className="field">
              <span className="field__label">Dificuldade</span>
              <select
                className="select"
                value={filterDifficulty}
                onChange={(e) => setFilterDifficulty(e.target.value)}
              >
                <option value="">Todas</option>
                <option value="EASY">Fácil</option>
                <option value="MEDIUM">Médio</option>
                <option value="HARD">Difícil</option>
              </select>
            </label>
            <Button variant="secondary" onClick={resetPractice} style={{ alignSelf: 'flex-end' }}>
              Reiniciar
            </Button>
          </div>

          {metrics && (
            <div className="chip-row">
              <span className="chip">
                Questões <strong>{metrics.totalQuestions}</strong>
              </span>
              <span className="chip">
                Respondidas <strong>{metrics.answeredQuestions}</strong>
              </span>
              <span className="chip">
                Acertos <strong>{metrics.correctAnswers}</strong>
              </span>
              <span className="chip">
                Precisão <strong>{metrics.accuracyPercent.toFixed(1)}%</strong>
              </span>
            </div>
          )}

          {loading && <p className="status">Carregando...</p>}

          {question ? (
            <div data-study-id={question.id}>
              <div className="quiz-stem">
                <Badge tone="info">{question.topic?.name || question.category || 'Geral'}</Badge>
                <p>{question.text}</p>
              </div>
              <ul className="quiz-options">
                {question.options.map((opt, idx) => (
                  <li key={idx}>
                    <label className="quiz-option">
                      <input
                        type="radio"
                        name="opt"
                        checked={selected === idx}
                        disabled={checked}
                        onChange={() => setSelected(idx)}
                      />
                      <span>{opt}</span>
                    </label>
                  </li>
                ))}
              </ul>
              {!checked ? (
                <Button onClick={checkAnswer} disabled={selected === null}>
                  Verificar
                </Button>
              ) : (
                <div>
                  <p
                    className={`feedback ${
                      result?.correct ? 'feedback--ok' : 'feedback--err'
                    }`}
                  >
                    {result?.correct ? 'Correto!' : 'Errado.'}
                  </p>
                  {result && (
                    <p className="status">
                      Resposta correta: {question.options[result.correctAnswer]} —{' '}
                      {result.explanation}
                    </p>
                  )}
                  {currentIndex + 1 < quiz.length && (
                    <div className="form-row">
                      <Button onClick={nextQuestion}>Próxima</Button>
                    </div>
                  )}
                </div>
              )}
            </div>
          ) : (
            <EmptyState
              title="Sem questões para este filtro"
              description="Ajuste o tópico ou a dificuldade para encontrar questões."
            />
          )}
        </Card>
      )}

      {tab === 'roadmaps' && (
        <RoadmapView
          onOpenSummary={openSummaryReader}
          onStudyNode={(roadmapSlug, nodeId) => {
            if (nodeId != null) {
              planAction('/api/study-plan/select-node', { slug: roadmapSlug, nodeId })
                .then(() => setTab('today'));
            } else {
              loadPlanToday(roadmapSlug);
              setTab('today');
            }
          }}
        />
      )}

      {tab === 'summaries' && (
        <Card>
          <div className="card__head">
            <h2 className="card__title">Resumos de Conteúdo</h2>
            <Badge tone="info">
              CCS {completeCount}/{completeness.length}
            </Badge>
          </div>

          <div className="form-row" style={{ marginTop: 0 }}>
            <Button onClick={() => enrichAll()} disabled={enriching}>
              {enriching ? 'Enriquecendo...' : 'Enriquecer todos'}
            </Button>
            <Button variant="secondary" onClick={() => enrichAll(true)} disabled={enriching}>
              Reprocessar
            </Button>
            {enrichError && <span className="status status--err">{enrichError}</span>}
          </div>

          <div className="split">
            <ul className="list">
              {summaries.map((s) => {
                const c = completenessById.get(s.id);
                return (
                  <li key={s.id} className="list__item">
                    <button
                      type="button"
                      className="list__btn"
                      onClick={() => {
                        setSummaryId(s.id);
                        setTab('documents');
                        setDocText(s.content || '');
                        setSelectedDocTitle(s.title);
                        setViewerDocsUrl(s.sourceUrl || '');
                        setViewerSummaryId(s.id);
                        setViewerOpen(false);
                        api<ReadingProgress>(`/api/reading-progress/${s.id}`)
                          .then((rp) => setReading((prev) => ({ ...prev, [s.id]: rp })))
                          .catch(() => undefined);
                      }}
                    >
                      {s.topic?.name || 'Geral'} — {s.title}
                    </button>
                    <Badge
                      tone={c?.complete ? 'success' : 'warning'}
                      title={
                        c
                          ? c.complete
                            ? 'Sumário completo (CCS)'
                            : `Seções: ${c.sections}. Faltam: ${
                                c.missingSections.join(', ') || 'nenhuma'
                              }`
                          : 'Completude não carregada'
                      }
                    >
                      {c ? (c.complete ? 'CCS' : `${c.sections}/8`) : '...'}
                    </Badge>
                    {(() => {
                      const rp = reading[s.id];
                      if (!rp) return null;
                      return (
                        <Badge tone={rp.done ? 'success' : 'info'}>
                          {rp.done ? 'Lido' : `Pag. ${rp.currentPage}/${rp.totalPages}`}
                        </Badge>
                      );
                    })()}
                    <Button
                      variant="ghost"
                      size="sm"
                      className="btn--icon"
                      onClick={() => deleteSummary(s.id)}
                      aria-label={`Remover resumo ${s.title}`}
                    >
                      <IconX size={16} />
                    </Button>
                  </li>
                );
              })}
            </ul>

            <div>
              {summary ? (
                <>
                  <h3>{summary.title}</h3>
                  <div className="form-row">
                    <Button onClick={() => enrichSummary(summary.id)} disabled={enriching}>
                      {enriching ? 'Enriquecendo...' : 'Enriquecer'}
                    </Button>
                    {(() => {
                      const c = completenessById.get(summary.id);
                      return c ? (
                        <Badge tone={c.complete ? 'success' : 'warning'}>
                          {c.complete ? 'CCS completo' : `${c.sections}/8 seções`}
                        </Badge>
                      ) : null;
                    })()}
                  </div>
                  <p className="prose" style={{ marginTop: '0.75rem' }}>
                    {summary.content}
                  </p>
                </>
              ) : (
                <EmptyState
                  title="Nenhum resumo"
                  description="Crie um resumo abaixo para começar a estudar o conteúdo."
                />
              )}
            </div>
          </div>

          <div className="form-row" style={{ marginTop: '1rem' }}>
            <input
              className="input"
              value={newSummaryTitle}
              onChange={(e) => setNewSummaryTitle(e.target.value)}
              placeholder="Título do resumo"
            />
            <textarea
              className="textarea"
              value={newSummaryContent}
              onChange={(e) => setNewSummaryContent(e.target.value)}
              placeholder="Conteúdo"
              rows={3}
              style={{ flexBasis: '100%' }}
            />
            <Button onClick={createSummary}>
              <IconPlus size={16} /> Adicionar resumo
            </Button>
          </div>
        </Card>
      )}

      {tab === 'flashcards' && (
        <Card>
          <div className="card__head">
            <h2 className="card__title">Flashcards</h2>
            <div className="form-row" style={{ marginTop: 0 }}>
              <Badge>{flashcards.length}</Badge>
              <Button variant="secondary" size="sm" onClick={async () => { try { const d = await api<any[]>('/api/flashcards/due'); setFlashcards(d); } catch {} }}>Revisar hoje</Button>
              <Button variant="ghost" size="sm" onClick={loadFlashcards}>Todos</Button>
            </div>
          </div>

          {flashcards.length === 0 ? (
            <EmptyState
              title="Nenhum flashcard"
              description="Crie flashcards de frente e verso para revisar rapidamente."
            />
          ) : (
            <div className="flashcard-grid">
              {flashcards.map((f) => (
                <div
                  key={f.id}
                  data-study-id={f.id}
                  className="flashcard"
                  role="button"
                  tabIndex={0}
                  onClick={(e) => {
                    if (e.target !== e.currentTarget) return;
                    setFlipped((p) => ({ ...p, [f.id]: !p[f.id] }));
                  }}
                  onKeyDown={(e) => {
                    if (e.target !== e.currentTarget) return;
                    if (e.key === 'Enter' || e.key === ' ') {
                      e.preventDefault();
                      setFlipped((p) => ({ ...p, [f.id]: !p[f.id] }));
                    }
                  }}
                >
                  <p className="flashcard__text">{flipped[f.id] ? f.back || '' : f.front}</p>
                  <span className="flashcard__meta">{f.topic?.name || ''}</span>
                  {flipped[f.id] && (
                    <div className="form-row" style={{ marginTop: '0.5rem' }}
                      onClick={(e) => e.stopPropagation()}
                      onKeyDown={(e) => e.stopPropagation()}>
                      <Button size="sm" variant="secondary" onClick={async () => { try { await api(`/api/flashcards/${f.id}/review`, { method:'POST', body: JSON.stringify({quality:2})}); await loadFlashcards(); } catch {} }}>Errei</Button>
                      <Button size="sm" onClick={async () => { try { await api(`/api/flashcards/${f.id}/review`, { method:'POST', body: JSON.stringify({quality:4})}); await loadFlashcards(); } catch {} }}>Acertei</Button>
                    </div>
                  )}
                  <Button
                    variant="ghost"
                    size="sm"
                    className="btn--icon"
                    onClick={(e) => {
                      e.stopPropagation();
                      deleteFlashcard(f.id);
                    }}
                    aria-label={`Remover flashcard ${f.front}`}
                  >
                    <IconX size={16} />
                  </Button>
                </div>
              ))}
            </div>
          )}

          <div className="form-row" style={{ marginTop: '1rem' }}>
            <input
              className="input"
              value={newFront}
              onChange={(e) => setNewFront(e.target.value)}
              placeholder="Frente"
            />
            <input
              className="input"
              value={newBack}
              onChange={(e) => setNewBack(e.target.value)}
              placeholder="Verso"
            />
            <Button onClick={createFlashcard}>
              <IconPlus size={16} /> Adicionar
            </Button>
          </div>
        </Card>
      )}

      {tab === 'exercises' && (
        <Card>
          <div className="card__head">
            <h2 className="card__title">Exercícios</h2>
            <Badge>{exercises.length}</Badge>
          </div>
          {exercises.length === 0 ? (
            <EmptyState
              title="Sem exercícios"
              description="Nenhum exercício disponível no momento."
            />
          ) : (
            <ul className="list">
              {exercises.map((e) => {
                const completed = completedExercises.has(e.id);
                return (
                  <li key={e.id} data-study-id={e.id} className="checklist__item">
                    <span className={`checklist__label ${completed ? 'is-done' : ''}`}>{e.title}</span>
                    <Badge tone="info">{e.difficulty || 'MEDIUM'}</Badge>
                    {e.topic?.name && <span className="status small">{e.topic.name}</span>}
                    {completed ? (
                      <Badge tone="success">concluido</Badge>
                    ) : (
                      <Badge>pendente</Badge>
                    )}
                    <Button
                      size="sm"
                      variant={completed ? 'ghost' : 'secondary'}
                      onClick={() => (completed ? undoExercise(e.id) : completeExercise(e.id))}
                    >
                      {completed ? 'Reabrir' : 'Concluir'}
                    </Button>
                    {e.description && (
                      <p className="status small" style={{ flexBasis: '100%' }}>
                        {e.description}
                      </p>
                    )}
                  </li>
                );
              })}
            </ul>
          )}
        </Card>
      )}

      {tab === 'documents' && (
        <Card>
          <div className="card__head">
            <h2 className="card__title">Documentos</h2>
            <Badge>{documents.length}</Badge>
          </div>

          <div className="form-row" style={{ marginTop: 0 }}>
            <input
              className="file-input"
              type="file"
              accept=".pdf,.md,.txt,.text"
              onChange={uploadDocument}
              disabled={uploading}
            />
            {uploading && <span className="status">Enviando...</span>}
          </div>

          {documents.length === 0 ? (
            <EmptyState
              title="Nenhum documento"
              description="Envie um arquivo PDF, Markdown ou TXT para extrair o texto."
            />
          ) : (
            <ul className="list" style={{ marginTop: '0.75rem' }}>
              {documents.map((d) => (
                <li key={d.id} className="list__item">
                  <span className="checklist__label">{d.filename}</span>
                  <span className="status small">{d.contentType}</span>
                  <Button variant="secondary" size="sm" onClick={() => viewDocText(d.id)}>
                    Abrir
                  </Button>
                  <Button
                    variant="secondary"
                    size="sm"
                    onClick={() => summarizeDoc(textForDocument(d))}
                    disabled={!textForDocument(d)}
                  >
                    Resumir
                  </Button>
                  <Button
                    variant="ghost"
                    size="sm"
                    className="btn--icon"
                    onClick={() => deleteDocument(d.id)}
                    aria-label={`Remover documento ${d.filename}`}
                  >
                    <IconX size={16} />
                  </Button>
                </li>
              ))}
            </ul>
          )}

          {selectedDocTitle ? (
            <>
              <div className="reader-head">
                <h3>{selectedDocTitle}</h3>
                <Button
                  variant="secondary"
                  size="sm"
                  onClick={() => {
                    setViewerSummaryId(null);
                    setViewerOpen(true);
                  }}
                >
                  Expandir
                </Button>
              </div>
              <PaginatedText text={docText} charsPerPage={1800} />
            </>
          ) : null}
        </Card>
      )}

      {tab === 'pomodoro' && (
        <Card>
          <div className="card__head">
            <h2 className="card__title">Pomodoro</h2>
            <Badge tone={isBreak ? 'info' : 'success'}>{isBreak ? 'pausa' : 'foco'}</Badge>
          </div>

          <div className="form-row" style={{ marginTop: 0 }}>
            <label className="field">
              <span className="field__label">Foco (min)</span>
              <input
                className="input"
                type="number"
                value={focusMin}
                onChange={(e) => setFocusMin(Number(e.target.value))}
                style={{ width: 80 }}
              />
            </label>
            <label className="field">
              <span className="field__label">Pausa (min)</span>
              <input
                className="input"
                type="number"
                value={breakMin}
                onChange={(e) => setBreakMin(Number(e.target.value))}
                style={{ width: 80 }}
              />
            </label>
          </div>

          <div className="pomodoro-display">
            <span className="pomodoro-display__phase">{isBreak ? 'Pausa' : 'Foco'}</span>
            <span className="pomodoro-display__time">
              {mm}:{ss}
            </span>
          </div>

          <div className="center-row">
            {!running ? (
              <Button onClick={startPomodoro}>Iniciar</Button>
            ) : (
              <Button variant="secondary" onClick={stopPomodoro}>
                Pausar
              </Button>
            )}
            <Button variant="ghost" onClick={resetPomodoro}>
              Resetar
            </Button>
          </div>

          <h3 style={{ marginTop: '1.5rem' }}>Sessões registradas</h3>
          {sessions.length === 0 ? (
            <p className="status">Nenhuma sessão registrada ainda.</p>
          ) : (
            <ul className="list">
              {sessions.map((s) => (
                <li key={s.id} className="list__item">
                  <span className="checklist__label">
                    {s.type} — {s.durationMinutes ?? 0} min{' '}
                    {s.topic?.name ? `(${s.topic.name})` : ''}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </Card>
      )}

      {tab === 'notes' && (
        <Card>
          <div className="card__head">
            <h2 className="card__title">Anotações (Feynman)</h2>
            <Badge>{notes.length}</Badge>
          </div>

          {notes.length === 0 ? (
            <EmptyState
              title="Nenhuma anotação"
              description="Explique um conceito com suas próprias palavras para fixar o aprendizado."
            />
          ) : (
            <ul className="list">
              {notes.map((n) => (
                <li key={n.id} className="checklist__item">
                  <span className="checklist__label">{n.title}</span>
                  <Button
                    variant="ghost"
                    size="sm"
                    className="btn--icon"
                    onClick={() => deleteNote(n.id)}
                    aria-label={`Remover anotação ${n.title}`}
                  >
                    <IconX size={16} />
                  </Button>
                  <p className="status small" style={{ flexBasis: '100%' }}>
                    {n.content}
                  </p>
                </li>
              ))}
            </ul>
          )}

          <div className="form-row" style={{ marginTop: '1rem' }}>
            <input
              className="input"
              value={newNoteTitle}
              onChange={(e) => setNewNoteTitle(e.target.value)}
              placeholder="Título"
            />
            <textarea
              className="textarea"
              value={newNoteContent}
              onChange={(e) => setNewNoteContent(e.target.value)}
              placeholder="Explique com suas palavras..."
              rows={4}
              style={{ flexBasis: '100%' }}
            />
            <Button onClick={createNote}>
              <IconPlus size={16} /> Adicionar anotação
            </Button>
          </div>
        </Card>
      )}

      <Card>
        <div className="card__head">
          <h2 className="card__title">Assistente LLM Local</h2>
          <Badge tone={llmStatus === null ? 'default' : llmStatus ? 'success' : 'danger'}>
            {llmStatus === null ? 'verificando' : llmStatus ? 'online' : 'offline'}
          </Badge>
        </div>
        <textarea
          className="textarea"
          value={llmText}
          onChange={(e) => setLlmText(e.target.value)}
          placeholder="Cole texto/contexto para dúvidas específicas..."
          rows={6}
        />
        <div className="form-row">
          <input
            className="input"
            value={llmQuestion}
            onChange={(e) => setLlmQuestion(e.target.value)}
            placeholder="Sua pergunta..."
          />
          <Button
            disabled={llmLoading}
            onClick={async () => {
              setLlmLoading(true);
              try {
                const r = await api<{ result: string }>('/api/llm/ask', {
                  method: 'POST',
                  body: JSON.stringify({
                    question: llmQuestion || 'Explique o contexto.',
                    context: llmText,
                  }),
                });
                setLlmResult(r.result);
              } catch {
                setLlmResult('Erro ao perguntar.');
              } finally {
                setLlmLoading(false);
              }
            }}
          >
            Perguntar
          </Button>
        </div>
        {llmLoading && <p className="status">Processando...</p>}
        {llmResult && <pre className="scroll-box">{llmResult}</pre>}
      </Card>

      <Modal
        open={viewerOpen}
        title={selectedDocTitle || 'Documento'}
        subtitle={
          docText ? `${docText.length.toLocaleString('pt-BR')} caracteres` : undefined
        }
        onClose={() => setViewerOpen(false)}
        footer={viewerDocsUrl ? (
          <a className="btn btn--secondary btn--sm" href={viewerDocsUrl} target="_blank" rel="noreferrer">
            Documentacao oficial
          </a>
        ) : undefined}
      >
        <PaginatedText
          text={docText}
          charsPerPage={viewerSummaryId ? 4000 : 5000}
          emptyLabel="Nenhum documento selecionado."
          initialPage={viewerSummaryId ? reading[viewerSummaryId]?.currentPage || 1 : 1}
          onPageChange={viewerSummaryId ? (page) => saveReadingPage(page) : undefined}
          onComplete={viewerSummaryId ? completeReading : undefined}
          completeLabel={
            viewerSummaryId && reading[viewerSummaryId]?.done
              ? 'Leitura concluida'
              : 'Concluir leitura'
          }
          completeDisabled={Boolean(viewerSummaryId && reading[viewerSummaryId]?.done)}
        />
      </Modal>
    </div>
  );
}
