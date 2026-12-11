import { useEffect, useState } from 'react';
import { api } from './api';
import StudyPage, { type StudyTab } from './StudyPage';
import type { RoadmapNode, RoadmapProgress } from './RoadmapView';
import Badge from './components/Badge';
import Button from './components/Button';
import Card from './components/Card';
import EmptyState from './components/EmptyState';
import Stat from './components/Stat';
import { IconBolt, IconPlus, IconX } from './components/icons';

interface ChecklistItem {
  id: number;
  label: string;
  completed: boolean;
  trigger: boolean;
  notificationEnabled?: boolean;
  notificationTime?: string;
}

interface NotifConfig {
  enabled: boolean;
  time?: string;
}

interface EmailConfig {
  enabled: boolean;
  email: string;
}

interface Profile {
  id: number;
  name: string;
  email: string;
  avatarUrl?: string;
}

interface Topic {
  id: number;
  name: string;
  description?: string;
  color?: string;
}

interface StudyToday {
  roadmapSlug: string;
  plan?: { id: number; status: string; percent: number; doneTasks: number; totalTasks: number } | null;
  planProgress?: { done: number; target: number; percent: number };
  tasks?: { id: number; type: string; status: string }[];
  goal?: { dailyPages?: number; dailyQuestions?: number; dailyExercises?: number };
  stats?: { streakDays?: number; focusMinutesToday?: number };
}

interface DashboardSummary {
  profileName: string;
  topicsCount: number;
  checklistTotal: number;
  checklistCompleted: number;
  questionsAnswered: number;
  correctAnswers: number;
  accuracyPercent: number;
  studyTimeMinutes: number;
}

export default function App() {
  const [view, setView] = useState<'dashboard' | 'study'>('dashboard');
  const [studyTab, setStudyTab] = useState<StudyTab>('questions');
  const [nextRoadmap, setNextRoadmap] = useState<RoadmapNode | null>(null);
  const [roadmapProgress, setRoadmapProgress] = useState<RoadmapProgress | null>(null);
  const [todayPlan, setTodayPlan] = useState<StudyToday | null>(null);
  const [items, setItems] = useState<ChecklistItem[]>([]);
  const [conn, setConn] = useState(false);
  const [connText, setConnText] = useState('conectando...');
  const [notif, setNotif] = useState<{ title: string; message: string } | null>(null);

  const [profile, setProfile] = useState<Profile | null>(null);
  const [dashboard, setDashboard] = useState<DashboardSummary | null>(null);
  const [profileName, setProfileName] = useState('');
  const [profileEmail, setProfileEmail] = useState('');

  const [topics, setTopics] = useState<Topic[]>([]);
  const [newTopicName, setNewTopicName] = useState('');

  const [emailCfg, setEmailCfg] = useState<EmailConfig>({ enabled: false, email: '' });
  const [emailStatus, setEmailStatus] = useState('');

  const [notifCfg, setNotifCfg] = useState<NotifConfig>({ enabled: false, time: '' });
  const [notifStatus, setNotifStatus] = useState('');

  const [newLabel, setNewLabel] = useState('');
  const [newTrigger, setNewTrigger] = useState(false);
  const [newTime, setNewTime] = useState('');
  const [newNotify, setNewNotify] = useState(true);

  async function loadChecklist() {
    try {
      const data = await api<ChecklistItem[]>('/api/checklist');
      setItems(data);
    } catch {
      /* ignore */
    }
  }
  async function loadEmailConfig() {
    try {
      const cfg = await api<EmailConfig>('/api/email-config');
      setEmailCfg(cfg);
      setEmailStatus(cfg.enabled ? `Ativo → ${cfg.email}` : 'Inativo');
    } catch {
      setEmailStatus('Erro ao carregar config');
    }
  }
  async function loadNotifConfig() {
    try {
      const cfg = await api<NotifConfig>('/api/notification-config');
      setNotifCfg(cfg);
      setNotifStatus(cfg.enabled ? 'Ativo' + (cfg.time ? ' → ' + cfg.time : '') : 'Inativo');
    } catch {
      setNotifStatus('Erro ao carregar config');
    }
  }
  async function loadProfile() {
    try {
      const p = await api<Profile>('/api/profile');
      setProfile(p);
      setProfileName(p.name);
      setProfileEmail(p.email || '');
    } catch {
      /* ignore */
    }
  }
  async function loadDashboard() {
    try {
      const d = await api<DashboardSummary>('/api/dashboard');
      setDashboard(d);
    } catch {
      /* ignore */
    }
  }
  async function loadTopics() {
    try {
      const data = await api<Topic[]>('/api/topics');
      setTopics(data);
    } catch {
      /* ignore */
    }
  }
  async function loadRoadmapWidget() {
    try {
      const [p, n] = await Promise.all([
        api<RoadmapProgress>('/api/roadmaps/backend/progress').catch(() => null),
        api<RoadmapNode | null>('/api/roadmaps/backend/next').catch(() => null),
      ]);
      setRoadmapProgress(p);
      setNextRoadmap(n ?? null);
    } catch {
      /* ignore */
    }
  }
  async function loadTodayPlan() {
    try {
      setTodayPlan(await api<StudyToday>('/api/study-plan/today'));
    } catch {
      /* ignore */
    }
  }
  async function addTopic() {
    const name = newTopicName.trim();
    if (!name) return;
    try {
      await api('/api/topics', { method: 'POST', body: JSON.stringify({ name }) });
      setNewTopicName('');
      await loadTopics();
      await loadDashboard();
    } catch {
      /* ignore */
    }
  }
  async function deleteTopic(id: number) {
    try {
      await api(`/api/topics/${id}`, { method: 'DELETE' });
      await loadTopics();
      await loadDashboard();
    } catch {
      /* ignore */
    }
  }
  async function saveProfile() {
    try {
      const p = await api<Profile>('/api/profile', {
        method: 'PUT',
        body: JSON.stringify({ name: profileName, email: profileEmail }),
      });
      setProfile(p);
    } catch {
      /* ignore */
    }
  }

  useEffect(() => {
    loadChecklist();
    loadEmailConfig();
    loadNotifConfig();
    loadProfile();
    loadDashboard();
    loadTopics();
    loadRoadmapWidget();
    loadTodayPlan();

    const es = new EventSource('/api/notifications/stream');
    es.onopen = () => {
      setConn(true);
      setConnText('conectado');
    };
    es.onerror = () => {
      setConn(false);
      setConnText('reconectando...');
    };
    es.addEventListener('notification', (e: MessageEvent) => {
      try {
        setNotif(JSON.parse(e.data));
      } catch {
        setNotif({ title: 'Notificação', message: e.data });
      }
    });
    es.addEventListener('dismiss', () => setNotif(null));
    return () => es.close();
  }, []);

  async function toggleItem(id: number) {
    await api(`/api/checklist/${id}/toggle`, { method: 'PUT' });
    await loadChecklist();
    await loadDashboard();
  }
  async function deleteItem(id: number) {
    await api(`/api/checklist/${id}`, { method: 'DELETE' });
    await loadChecklist();
    await loadDashboard();
  }
  async function updateItemNotif(id: number, body: { enabled?: boolean; time?: string }) {
    await api(`/api/checklist/${id}/notification`, { method: 'PUT', body: JSON.stringify(body) });
    await loadChecklist();
  }
  async function addItem() {
    const label = newLabel.trim();
    if (!label) return;
    await api('/api/checklist', {
      method: 'POST',
      body: JSON.stringify({
        label,
        trigger: newTrigger,
        notificationTime: newTime,
        notificationEnabled: newNotify,
      }),
    });
    setNewLabel('');
    setNewTrigger(false);
    setNewTime('');
    setNewNotify(true);
    await loadChecklist();
    await loadDashboard();
  }

  async function toggleEmail(enabled: boolean) {
    try {
      const cfg = await api<EmailConfig>('/api/email-config/toggle', {
        method: 'POST',
        body: JSON.stringify({ enabled }),
      });
      setEmailCfg(cfg);
      setEmailStatus(cfg.enabled ? `Ativo → ${cfg.email}` : 'Inativo');
    } catch {
      setEmailCfg((c) => ({ ...c, enabled: !enabled }));
      setEmailStatus('Erro ao alterar');
    }
  }
  async function toggleNotif(enabled: boolean) {
    try {
      const cfg = await api<NotifConfig>('/api/notification-config/toggle', {
        method: 'POST',
        body: JSON.stringify({ enabled }),
      });
      setNotifCfg(cfg);
      setNotifStatus(cfg.enabled ? 'Ativo' + (cfg.time ? ' → ' + cfg.time : '') : 'Inativo');
    } catch {
      setNotifCfg((c) => ({ ...c, enabled: !enabled }));
      setNotifStatus('Erro ao alterar');
    }
  }
  async function saveNotifTime() {
    try {
      const cfg = await api<NotifConfig>('/api/notification-config/time', {
        method: 'POST',
        body: JSON.stringify({ time: notifCfg.time }),
      });
      setNotifCfg(cfg);
      setNotifStatus(cfg.enabled ? 'Ativo' + (cfg.time ? ' → ' + cfg.time : '') : 'Inativo');
    } catch {
      setNotifStatus('Erro ao salvar horário');
    }
  }

  const displayName = dashboard?.profileName || profile?.name || 'Henrique';
  const studyTime = dashboard?.studyTimeMinutes ?? 0;
  const checklistCompleted = dashboard?.checklistCompleted ?? 0;
  const checklistTotal = dashboard?.checklistTotal ?? 0;

  return (
    <>
      <header className="app-header">
        <div className="app-header__inner">
          <div className="brand">
            <span className="brand__led" aria-hidden="true" />
            <h1 className="brand__title">StudyNotify</h1>
          </div>
          <nav className="app-nav" aria-label="Navegação principal">
            <button
              type="button"
              className="nav-btn"
              aria-current={view === 'dashboard' ? 'page' : undefined}
              onClick={() => setView('dashboard')}
            >
              Dashboard
            </button>
            <button
              type="button"
              className="nav-btn"
              aria-current={view === 'study' ? 'page' : undefined}
              onClick={() => {
                setStudyTab('questions');
                setView('study');
              }}
            >
              Estudos
            </button>
          </nav>
          <span className="conn-badge">
            <span className={`conn ${conn ? '' : 'off'}`} aria-hidden="true" />
            <span>{connText}</span>
          </span>
        </div>
      </header>

      <main className="app-main">
        {view === 'study' ? (
          <StudyPage initialTab={studyTab} />
        ) : (
          <div className="page-stack">
            <section className="hero">
              <div className="hero__copy">
                <span className="hero__eyebrow">// sessão de estudo</span>
                <h2 className="hero__title">Olá, {displayName}</h2>
                <p className="hero__sub">
                  Suas notificações periódicas só desativam quando a tarefa gatilho da checklist
                  é marcada.
                </p>
              </div>
              <div className="hero__panel">
                <span className="hero__label">Tempo estudado</span>
                <span className="hero__metric mono">
                  {studyTime}
                  <small>min</small>
                </span>
                <span className="hero__hint">
                  Checklist concluída: {checklistCompleted}/{checklistTotal}
                </span>
              </div>
            </section>

            <section className="stat-grid" aria-label="Resumo do progresso">
              <Stat
                wide
                tone="primary"
                label="Precisão"
                value={`${dashboard?.accuracyPercent ?? 0}%`}
                meta={`${dashboard?.correctAnswers ?? 0} de ${
                  dashboard?.questionsAnswered ?? 0
                } questões corretas`}
              />
              <Stat label="Tópicos" value={dashboard?.topicsCount ?? 0} meta="matérias" />
              <Stat
                label="Checklist"
                value={`${checklistCompleted}/${checklistTotal}`}
                meta="tarefas concluídas"
              />
              <Stat
                wide
                tone="amber"
                label="Questões respondidas"
                value={dashboard?.questionsAnswered ?? 0}
                meta={
                  <>
                    acerto de {dashboard?.accuracyPercent ?? 0}% (
                    {dashboard?.correctAnswers ?? 0} certas)
                  </>
                }
              />
              <Stat
                wide
                label="Tempo estudado"
                value={
                  <>
                    {studyTime}
                    <small>min</small>
                  </>
                }
                meta="registrado no pomodoro"
              />
            </section>

            <div className="dashboard-grid">
              <div className="column">
                <Card accent>
                  <div className="card__head">
                    <h2 className="card__title">Checklist de estudo</h2>
                    <Badge tone={conn ? 'success' : 'danger'}>{connText}</Badge>
                  </div>

                  {items.length === 0 ? (
                    <EmptyState
                      title="Nenhuma tarefa na checklist"
                      description="Adicione a primeira tarefa abaixo para começar a acompanhar seus estudos."
                    />
                  ) : (
                    <ul className="checklist">
                      {items.map((item) => (
                        <li key={item.id} className="checklist__item">
                          <label className="check">
                            <input
                              type="checkbox"
                              checked={item.completed}
                              onChange={() => toggleItem(item.id)}
                            />
                            <span
                              className={`checklist__label ${
                                item.completed ? 'is-done' : ''
                              }`}
                            >
                              {item.label}
                            </span>
                          </label>
                          {item.trigger && (
                            <Badge tone="danger">
                              <IconBolt size={12} /> gatilho
                            </Badge>
                          )}
                          <span className="checklist__notif">
                            <label className="check" title="Ativar notificação">
                              <input
                                type="checkbox"
                                checked={item.notificationEnabled !== false}
                                onChange={(e) =>
                                  updateItemNotif(item.id, { enabled: e.target.checked })
                                }
                              />
                              <span className="muted small">notificar</span>
                            </label>
                            <input
                              className="input input--time"
                              type="time"
                              value={item.notificationTime || ''}
                              title="Horário da notificação"
                              onChange={(e) =>
                                updateItemNotif(item.id, { time: e.target.value })
                              }
                            />
                          </span>
                          <Button
                            variant="ghost"
                            size="sm"
                            className="btn--icon"
                            onClick={() => deleteItem(item.id)}
                            aria-label={`Remover ${item.label}`}
                          >
                            <IconX size={16} />
                          </Button>
                        </li>
                      ))}
                    </ul>
                  )}

                  <div className="form-row">
                    <input
                      className="input"
                      value={newLabel}
                      onChange={(e) => setNewLabel(e.target.value)}
                      placeholder="Nova tarefa..."
                    />
                    <label className="check">
                      <input
                        type="checkbox"
                        checked={newTrigger}
                        onChange={(e) => setNewTrigger(e.target.checked)}
                      />
                      gatilho
                    </label>
                    <input
                      className="input input--time"
                      type="time"
                      value={newTime}
                      onChange={(e) => setNewTime(e.target.value)}
                      title="Horário da notificação"
                    />
                    <label className="check">
                      <input
                        type="checkbox"
                        checked={newNotify}
                        onChange={(e) => setNewNotify(e.target.checked)}
                      />
                      notificar
                    </label>
                    <Button onClick={addItem}>
                      <IconPlus size={16} /> Adicionar
                    </Button>
                  </div>
                </Card>

                <Card>
                  <div className="card__head">
                    <h2 className="card__title">Tópicos / Matérias</h2>
                    <Badge>{topics.length}</Badge>
                  </div>

                  {topics.length === 0 ? (
                    <EmptyState
                      title="Nenhum tópico cadastrado"
                      description="Crie matérias para organizar questões, resumos e flashcards."
                    />
                  ) : (
                    <ul className="list">
                      {topics.map((t) => (
                        <li key={t.id} className="list__item">
                          <span
                            className="topic-color"
                            style={{ background: t.color || undefined }}
                            aria-hidden="true"
                          />
                          <span className="checklist__label">{t.name}</span>
                          {t.description && (
                            <span className="status small">{t.description}</span>
                          )}
                          <Button
                            variant="ghost"
                            size="sm"
                            className="btn--icon"
                            onClick={() => deleteTopic(t.id)}
                            aria-label={`Remover tópico ${t.name}`}
                          >
                            <IconX size={16} />
                          </Button>
                        </li>
                      ))}
                    </ul>
                  )}

                  <div className="form-row">
                    <input
                      className="input"
                      value={newTopicName}
                      onChange={(e) => setNewTopicName(e.target.value)}
                      placeholder="Novo tópico..."
                    />
                    <Button onClick={addTopic}>
                      <IconPlus size={16} /> Adicionar
                    </Button>
                  </div>
                </Card>
              </div>

              <div className="column">
                <Card>
                  <div className="card__head">
                    <h2 className="card__title">Proximo passo do roadmap</h2>
                    <Badge tone="info">
                      {roadmapProgress ? `${roadmapProgress.percent.toFixed(0)}%` : '-'}
                    </Badge>
                  </div>
                  {roadmapProgress && (
                    <div className="roadmap-overview">
                      <span className="status">
                        {roadmapProgress.doneNodes}/{roadmapProgress.totalNodes} topicos concluidos
                      </span>
                      <div
                        className="roadmap-progress"
                        role="progressbar"
                        aria-valuenow={roadmapProgress.percent}
                        aria-valuemin={0}
                        aria-valuemax={100}
                      >
                        <span
                          className="roadmap-progress__bar"
                          style={{ width: `${roadmapProgress.percent}%` }}
                        />
                      </div>
                    </div>
                  )}
                  {nextRoadmap ? (
                    <>
                      <p className="prose">
                        <strong>{nextRoadmap.title}</strong>
                      </p>
                      {nextRoadmap.description && (
                        <p className="status">{nextRoadmap.description}</p>
                      )}
                    </>
                  ) : (
                    <p className="status">Trilha concluida ou indisponivel.</p>
                  )}
                  {todayPlan?.planProgress && (
                    <div style={{ marginTop: '0.75rem' }}>
                      <span className="status">
                        Meta do dia: {todayPlan.planProgress.done}/{todayPlan.planProgress.target} tarefas (
                        {(todayPlan.planProgress.percent ?? 0).toFixed(0)}%)
                        {todayPlan.stats?.streakDays ? ` - streak ${todayPlan.stats.streakDays} dias` : ''}
                      </span>
                      <div
                        className="roadmap-progress roadmap-progress--sm"
                        role="progressbar"
                        aria-valuenow={todayPlan.planProgress.percent}
                        aria-valuemin={0}
                        aria-valuemax={100}
                        aria-label="Progresso da meta do dia"
                      >
                        <span
                          className="roadmap-progress__bar"
                          style={{ width: `${todayPlan.planProgress.percent}%` }}
                        />
                      </div>
                    </div>
                  )}
                  <div className="form-row">
                    <Button
                      onClick={() => {
                        setStudyTab('today');
                        setView('study');
                      }}
                    >
                      Abrir Hoje
                    </Button>
                    <Button
                      variant="secondary"
                      onClick={() => {
                        setStudyTab('roadmaps');
                        setView('study');
                      }}
                    >
                      Abrir roadmap
                    </Button>
                  </div>
                </Card>

                <Card>
                  <div className="card__head">
                    <h2 className="card__title">Perfil</h2>
                  </div>
                  <div className="field">
                    <label className="field__label" htmlFor="profile-name">
                      Nome
                    </label>
                    <input
                      id="profile-name"
                      className="input"
                      value={profileName}
                      onChange={(e) => setProfileName(e.target.value)}
                      placeholder="Nome"
                    />
                  </div>
                  <div className="field" style={{ marginTop: '0.75rem' }}>
                    <label className="field__label" htmlFor="profile-email">
                      Email
                    </label>
                    <input
                      id="profile-email"
                      className="input"
                      value={profileEmail}
                      onChange={(e) => setProfileEmail(e.target.value)}
                      placeholder="Email"
                    />
                  </div>
                  <div className="form-row">
                    <Button onClick={saveProfile}>Salvar</Button>
                  </div>
                </Card>

                <Card>
                  <div className="card__head">
                    <h2 className="card__title">Notificações do site</h2>
                    <Badge tone={notifCfg.enabled ? 'success' : 'default'}>
                      {notifCfg.enabled ? 'ativo' : 'inativo'}
                    </Badge>
                  </div>
                  <div className="field">
                    <label className="check">
                      <input
                        type="checkbox"
                        checked={notifCfg.enabled}
                        onChange={(e) => toggleNotif(e.target.checked)}
                      />
                      <span>Ativar notificações</span>
                    </label>
                  </div>
                  <div className="form-row">
                    <label className="field" style={{ flex: '1 1 8rem' }}>
                      <span className="field__label">Horário global</span>
                      <input
                        className="input input--time"
                        type="time"
                        value={notifCfg.time || ''}
                        onChange={(e) => setNotifCfg({ ...notifCfg, time: e.target.value })}
                      />
                    </label>
                    <Button variant="secondary" onClick={saveNotifTime}>
                      Salvar
                    </Button>
                  </div>
                  <p className="status" style={{ marginTop: '0.5rem' }}>
                    {notifStatus}
                  </p>
                </Card>

                <Card>
                  <div className="card__head">
                    <h2 className="card__title">Notificações por Email</h2>
                    <Badge tone={emailCfg.enabled ? 'success' : 'default'}>
                      {emailCfg.enabled ? 'ativo' : 'inativo'}
                    </Badge>
                  </div>
                  <p className="status">
                    Configure seu email no application.properties (studynotify.email.to).
                  </p>
                  <div className="field" style={{ marginTop: '0.75rem' }}>
                    <label className="check">
                      <input
                        type="checkbox"
                        checked={emailCfg.enabled}
                        onChange={(e) => toggleEmail(e.target.checked)}
                      />
                      <span>Ativar notificações por email</span>
                    </label>
                  </div>
                  <p
                    className={`status ${emailCfg.enabled ? 'status--ok' : 'status--err'}`}
                    style={{ marginTop: '0.5rem' }}
                  >
                    {emailStatus}
                  </p>
                </Card>

                <Card>
                  <div className="card__head">
                    <h2 className="card__title">Como funciona</h2>
                  </div>
                  <p className="prose">
                    Uma notificação aparece de tempos em tempos. Ela não pode ser fechada
                    manualmente: só desaparece quando você marca a tarefa marcada como{' '}
                    <em>gatilho</em> na checklist.
                  </p>
                </Card>
              </div>
            </div>
          </div>
        )}
      </main>

      {notif && (
        <div id="notification" role="alert" aria-live="assertive">
          <h3>{notif.title || 'Notificação'}</h3>
          <p>{notif.message}</p>
          <div className="hint">Marque a tarefa "gatilho" da checklist para desativar.</div>
        </div>
      )}
    </>
  );
}
