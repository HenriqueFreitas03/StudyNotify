import { useEffect, useState } from 'react';
import { api } from './api';
import StudyPage from './StudyPage';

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

    const es = new EventSource('/api/notifications/stream');
    es.onopen = () => { setConn(true); setConnText('conectado'); };
    es.onerror = () => { setConn(false); setConnText('reconectando...'); };
    es.addEventListener('notification', (e: MessageEvent) => {
      try { setNotif(JSON.parse(e.data)); } catch { setNotif({ title: 'Notificação', message: e.data }); }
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
      body: JSON.stringify({ label, trigger: newTrigger, notificationTime: newTime, notificationEnabled: newNotify }),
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
      const cfg = await api<EmailConfig>('/api/email-config/toggle', { method: 'POST', body: JSON.stringify({ enabled }) });
      setEmailCfg(cfg);
      setEmailStatus(cfg.enabled ? `Ativo → ${cfg.email}` : 'Inativo');
    } catch {
      setEmailCfg((c) => ({ ...c, enabled: !enabled }));
      setEmailStatus('Erro ao alterar');
    }
  }
  async function toggleNotif(enabled: boolean) {
    try {
      const cfg = await api<NotifConfig>('/api/notification-config/toggle', { method: 'POST', body: JSON.stringify({ enabled }) });
      setNotifCfg(cfg);
      setNotifStatus(cfg.enabled ? 'Ativo' + (cfg.time ? ' → ' + cfg.time : '') : 'Inativo');
    } catch {
      setNotifCfg((c) => ({ ...c, enabled: !enabled }));
      setNotifStatus('Erro ao alterar');
    }
  }
  async function saveNotifTime() {
    try {
      const cfg = await api<NotifConfig>('/api/notification-config/time', { method: 'POST', body: JSON.stringify({ time: notifCfg.time }) });
      setNotifCfg(cfg);
      setNotifStatus(cfg.enabled ? 'Ativo' + (cfg.time ? ' → ' + cfg.time : '') : 'Inativo');
    } catch {
      setNotifStatus('Erro ao salvar horário');
    }
  }

  return (
    <>
      <header>
        <h1>StudyNotify</h1>
        <p>Olá, {profile?.name || 'Henrique'} — notificações periódicas desativadas apenas ao marcar a tarefa da checklist.</p>
        <div className="add-row" style={{ marginTop: '.5rem' }}>
          <button onClick={() => setView('dashboard')}>Dashboard</button>
          <button onClick={() => setView('study')}>Estudos</button>
        </div>
      </header>
      <main>
        {view === 'study' ? <StudyPage /> : (
        <>
        <div className="card">
          <h2>Dashboard</h2>
          <div className="add-row" style={{ flexWrap: 'wrap' }}>
            <span className="status">Olá, {dashboard?.profileName || profile?.name || 'Henrique'}</span>
            <span className="status">Tópicos: {dashboard?.topicsCount ?? 0}</span>
            <span className="status">Checklist: {dashboard?.checklistCompleted ?? 0}/{dashboard?.checklistTotal ?? 0}</span>
            <span className="status">Questões: {dashboard?.questionsAnswered ?? 0} (acerto {dashboard?.accuracyPercent ?? 0}%)</span>
            <span className="status">Tempo estudado: {dashboard?.studyTimeMinutes ?? 0} min</span>
          </div>
        </div>
        <div className="card">
          <h2>Tópicos / Matérias</h2>
          <ul className="checklist">
            {topics.map((t) => (
              <li key={t.id}>
                <span className="label" style={{ color: t.color || undefined }}>{t.name}</span>
                {t.description && <span className="status" style={{ marginLeft: '.5rem' }}>{t.description}</span>}
                <button className="del" onClick={() => deleteTopic(t.id)}>&#10005;</button>
              </li>
            ))}
          </ul>
          <div className="add-row">
            <input value={newTopicName} onChange={(e) => setNewTopicName(e.target.value)} placeholder="Novo tópico..." />
            <button onClick={addTopic}>Adicionar</button>
          </div>
        </div>

        <div className="card">
          <h2>Perfil</h2>
          <div className="add-row">
            <input value={profileName} onChange={(e) => setProfileName(e.target.value)} placeholder="Nome" />
            <input value={profileEmail} onChange={(e) => setProfileEmail(e.target.value)} placeholder="Email" />
            <button onClick={saveProfile}>Salvar</button>
          </div>
        </div>
        <div className="card">
          <h2>Checklist de estudo <span className="status"><span className={`conn ${conn ? '' : 'off'}`}></span>{connText}</span></h2>
          <ul className="checklist">
            {items.map((item) => (
              <li key={item.id}>
                <input type="checkbox" checked={item.completed} onChange={() => toggleItem(item.id)} />
                <span className="label">{item.label}</span>
                {item.trigger && <span className="trigger-badge active">gatilho</span>}
                <span style={{ display: 'flex', alignItems: 'center', gap: '.35rem' }}>
                  <input type="checkbox" checked={item.notificationEnabled !== false} title="Ativar notificação"
                    onChange={(e) => updateItemNotif(item.id, { enabled: e.target.checked })} />
                  <input type="time" value={item.notificationTime || ''} title="Horário da notificação"
                    onChange={(e) => updateItemNotif(item.id, { time: e.target.value })} />
                </span>
                <button className="del" onClick={() => deleteItem(item.id)}>×</button>
              </li>
            ))}
          </ul>
          <div className="add-row">
            <input value={newLabel} onChange={(e) => setNewLabel(e.target.value)} placeholder="Nova tarefa..." />
            <label><input type="checkbox" checked={newTrigger} onChange={(e) => setNewTrigger(e.target.checked)} /> gatilho</label>
            <input type="time" value={newTime} onChange={(e) => setNewTime(e.target.value)} title="Horário da notificação" />
            <label><input type="checkbox" checked={newNotify} onChange={(e) => setNewNotify(e.target.checked)} /> notificar</label>
            <button onClick={addItem}>Adicionar</button>
          </div>
        </div>

        <div className="card">
          <h2>Notificações do site</h2>
          <div className="notif-settings">
            <label style={{ display: 'flex', alignItems: 'center', gap: '.5rem', cursor: 'pointer' }}>
              <input type="checkbox" checked={notifCfg.enabled} onChange={(e) => toggleNotif(e.target.checked)} />
              <span>Ativar notificações</span>
            </label>
            <label style={{ display: 'flex', alignItems: 'center', gap: '.5rem' }}>
              <span className="status">Horário global:</span>
              <input type="time" value={notifCfg.time || ''} onChange={(e) => setNotifCfg({ ...notifCfg, time: e.target.value })} />
              <button onClick={saveNotifTime}>Salvar</button>
            </label>
          </div>
          <p className="status" style={{ marginTop: '.5rem' }}>{notifStatus}</p>
        </div>

        <div className="card">
          <h2>Notificações por Email</h2>
          <p className="status">Configure seu email no application.properties (studynotify.email.to).</p>
          <div className="add-row" style={{ marginTop: '1rem', alignItems: 'center' }}>
            <label style={{ display: 'flex', alignItems: 'center', gap: '.5rem', cursor: 'pointer', fontSize: '.95rem' }}>
              <input type="checkbox" checked={emailCfg.enabled} onChange={(e) => toggleEmail(e.target.checked)} />
              <span>Ativar notificações por email</span>
            </label>
          </div>
          <p className="status" style={{ marginTop: '.5rem', color: emailCfg.enabled ? '#22c55e' : '#ef4444' }}>{emailStatus}</p>
        </div>

        <div className="card">
          <h2>Como funciona</h2>
          <p className="status">
            Uma notificação aparece de tempos em tempos. Ela não pode ser fechada manualmente:
            só desaparece quando você marca a tarefa marcada como <em>gatilho</em> na checklist.
          </p>
        </div>
        </>
        )}
      </main>

      {notif && (
        <div id="notification" className="show">
          <h3>{notif.title || 'Notificação'}</h3>
          <p>{notif.message}</p>
          <div className="hint">Marque a tarefa "gatilho" da checklist para desativar.</div>
        </div>
      )}
    </>
  );
}
