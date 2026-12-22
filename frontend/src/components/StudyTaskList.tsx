import Badge from './Badge';
import Button from './Button';
import Card from './Card';
import RoadmapPath, { type RoadmapPathData } from './RoadmapPath';

export interface StudyTask {
  id: number;
  type: string;
  targetCount: number;
  progressCount: number;
  status: string;
  summaryId?: number | null;
  exerciseId?: number | null;
  topicId?: number | null;
  nodeId?: number | null;
  orderIndex: number;
}

export interface StudyPlanCriteria {
  minQuizScore: number;
  quizAttempts: number;
  quizCorrect: number;
  quizAccuracyPercent: number;
  quizMet: boolean;
  quizRequired: number;
  exercisesDoneToday: number;
}

export interface StudyPlanPack {
  nodeId: number | null;
  topicId: number | null;
  summaryId: number | null;
  summaryComplete: boolean;
  docsUrl: string | null;
  questions: number;
  flashcards: number;
  flashcardsDue: number;
  exercises: number;
  contentStatus?: string;
  contentMissing?: string[];
  ready?: boolean;
}

export interface StudyPlanPayload {
  roadmapSlug: string;
  criteria?: StudyPlanCriteria;
  pack?: StudyPlanPack;
  goal: {
    roadmapSlug?: string;
    dailyMinutes?: number;
    dailyPages?: number;
    dailyQuestions?: number;
    dailyExercises?: number;
    weeklyNodes?: number;
  };
  plan?: {
    id: number;
    date?: string;
    status: string;
    percent: number;
    doneTasks: number;
    totalTasks: number;
  };
  tasks: StudyTask[];
  planProgress?: { done: number; target: number; percent: number };
  nextNode?: { id: number; title: string; status?: string } | null;
  stats?: { streakDays?: number; focusMinutesToday?: number };
  completedToday?: { id: number; title: string; completedAt: string }[];
  dayStatus?: string;
  goalMetToday?: boolean;
  trailComplete?: boolean;
  roadmapPath?: RoadmapPathData | null;
}

const TASK_LABEL: Record<string, string> = {
  READ_CONTENT: 'Ler conteudo',
  ANSWER_QUESTIONS: 'Praticar questoes',
  DO_EXERCISE: 'Fazer exercicio',
  REVIEW_FLASHCARDS: 'Revisar flashcards',
  COMPLETE_NODE: 'Concluir no',
};

const STATUS_LABEL: Record<string, string> = {
  PENDING: 'pendente',
  IN_PROGRESS: 'em andamento',
  DONE: 'concluida',
};

const STATUS_TONE: Record<string, 'default' | 'info' | 'success' | 'warning'> = {
  PENDING: 'default',
  IN_PROGRESS: 'info',
  DONE: 'success',
};

interface Props {
  plan: StudyPlanPayload;
  loading?: boolean;
  roadmaps?: { slug: string; title: string }[];
  onSelectRoadmap?: (slug: string) => void;
  onTaskAction: (task: StudyTask) => void;
  onAdjust: (task: StudyTask, delta: number) => void;
  onRefresh: () => void;
  onFinishDay?: () => void;
  onContinueDay?: () => void;
  onSelectNode?: (nodeId: number) => void;
  onOpenRoadmap?: () => void;
}

export default function StudyTaskList({
  plan, loading, roadmaps, onSelectRoadmap, onTaskAction, onAdjust, onRefresh,
  onFinishDay, onContinueDay, onSelectNode, onOpenRoadmap,
}: Props) {
  const percent = plan.planProgress?.percent ?? plan.plan?.percent ?? 0;
  const done = plan.planProgress?.done ?? 0;
  const total = plan.planProgress?.target ?? plan.tasks.length;
  const contentReady = plan.pack?.ready ?? plan.pack?.contentStatus === 'READY';
  const contentMissing = plan.pack?.contentMissing ?? [];
  const dayStatus = plan.dayStatus ?? 'ACTIVE';

  return (
    <Card>
      <div className="card__head">
        <h2 className="card__title">Hoje - plano de estudo</h2>
        <div className="form-row" style={{ marginTop: 0 }}>
          <Badge tone={percent >= 100 ? 'success' : 'info'}>{percent.toFixed(0)}% do dia</Badge>
          <Button variant="ghost" size="sm" onClick={onRefresh} disabled={loading}>
            {loading ? 'Atualizando...' : 'Atualizar'}
          </Button>
        </div>
      </div>

      {roadmaps && roadmaps.length > 0 && onSelectRoadmap && (
        <div className="form-row" style={{ marginTop: 0 }}>
          <label className="field">
            <span className="field__label">Roadmap do dia</span>
            <select
              className="select"
              value={plan.roadmapSlug}
              onChange={(e) => onSelectRoadmap(e.target.value)}
            >
              {roadmaps.map((r) => (
                <option key={r.slug} value={r.slug}>{r.title || r.slug}</option>
              ))}
            </select>
          </label>
        </div>
      )}

      <div className="roadmap-overview">
        <span className="status">
          {plan.nextNode ? `No atual: ${plan.nextNode.title}` : 'Nenhum no pendente'} - {done}/{total} tarefas
          {plan.stats?.streakDays ? ` - streak ${plan.stats.streakDays} dias` : ''}
        </span>
        <div
          className="roadmap-progress"
          role="progressbar"
          aria-valuenow={percent}
          aria-valuemin={0}
          aria-valuemax={100}
          aria-label="Progresso do dia"
        >
          <span className="roadmap-progress__bar" style={{ width: `${percent}%` }} />
        </div>
      </div>

      <div className="chip-row">
        <span className="chip">
          Paginas <strong>{plan.goal.dailyPages ?? 0}</strong>
        </span>
        <span className="chip">
          Questoes <strong>{plan.goal.dailyQuestions ?? 0}</strong>
        </span>
        <span className="chip">
          Exercicios <strong>{plan.goal.dailyExercises ?? 0}</strong>
        </span>
        <span className="chip">
          Foco hoje <strong>{plan.stats?.focusMinutesToday ?? 0} min</strong>
        </span>
      </div>

      {plan.criteria && (
        <div className="chip-row">
          <span className="chip">
            Acerto do dia <strong>{plan.criteria.quizCorrect}/{plan.criteria.quizAttempts}</strong>{' '}
            ({plan.criteria.quizAccuracyPercent}%)
          </span>
          <Badge tone={plan.criteria.quizMet ? 'success' : 'warning'}>
            meta {plan.criteria.minQuizScore}%
          </Badge>
          <span className="chip">
            Exercicios hoje <strong>{plan.criteria.exercisesDoneToday}</strong>
          </span>
        </div>
      )}

      {plan.pack && (
        <div className="chip-row">
          <span className="chip">Pacote do no: <strong>{plan.pack.questions}</strong> questoes</span>
          <span className="chip"><strong>{plan.pack.flashcards}</strong> flashcards ({plan.pack.flashcardsDue} devidos)</span>
          <span className="chip"><strong>{plan.pack.exercises}</strong> exercicios</span>
          <Badge tone={contentReady ? 'success' : 'warning'}>
            {contentReady ? 'conteudo real pronto' : 'no em preparacao'}
          </Badge>
          <Badge tone={plan.pack.summaryComplete ? 'success' : 'warning'}>
            {plan.pack.summaryComplete ? 'resumo CCS real' : 'resumo CCS incompleto'}
          </Badge>
          {plan.pack.docsUrl && (
            <a className="btn btn--secondary btn--sm" href={plan.pack.docsUrl} target="_blank" rel="noreferrer">
              Documentacao oficial
            </a>
          )}
        </div>
      )}

      {plan.pack && !contentReady && (
        <p className="status status--warn" role="status">
          Este no esta <strong>em preparacao</strong> e nao pode ser concluido.
          {contentMissing.length > 0 ? ` Conteudo real pendente: ${contentMissing.join(', ')}.` : ''}
          {' '}Use a aba Roadmap para acompanhar a curadoria ou continue com outro no pronto.
          {onOpenRoadmap && (
            <>
              {' '}
              <Button size="sm" variant="ghost" onClick={onOpenRoadmap}>Abrir roadmap</Button>
            </>
          )}
        </p>
      )}

      {plan.completedToday && plan.completedToday.length > 0 && (
        <div className="chip-row" aria-label="Nos concluidos hoje">
          <span className="status small">Concluidos hoje:</span>
          {plan.completedToday.map((n) => (
            <Badge key={n.id} tone="success">{n.title}</Badge>
          ))}
        </div>
      )}

      <div className="day-actions form-row" style={{ marginTop: 0 }}>
        {onFinishDay && dayStatus !== 'FINISHED' && dayStatus !== 'TRAIL_COMPLETE' && (
          <Button size="sm" variant="ghost" disabled={loading} onClick={onFinishDay}>
            Encerrar o dia
          </Button>
        )}
        {onContinueDay && (dayStatus === 'GOAL_MET' || (plan.goalMetToday && dayStatus !== 'TRAIL_COMPLETE')) && (
          <Button size="sm" variant="secondary" disabled={loading} onClick={onContinueDay}>
            Continuar para o proximo no
          </Button>
        )}
        {dayStatus === 'FINISHED' && (
          <Badge tone="info">Dia encerrado</Badge>
        )}
        {dayStatus === 'TRAIL_COMPLETE' && (
          <Badge tone="success">Trilha concluida</Badge>
        )}
      </div>

      {plan.roadmapPath && (
        <RoadmapPath
          path={plan.roadmapPath}
          compact
          onSelectNode={onSelectNode}
          busy={loading}
        />
      )}

      {plan.tasks.length === 0 ? (
        <p className="status">Nenhuma tarefa para hoje. Atualize ou conclua o no atual do roadmap.</p>
      ) : (
        <ul className="plan-list">
          {plan.tasks.map((task) => {
            const noTarget = task.targetCount <= 0;
            const pct = noTarget
              ? 0
              : Math.round((Math.min(task.progressCount, task.targetCount) * 100) / task.targetCount);
            const taskLabel = TASK_LABEL[task.type] ?? task.type;
            const taskStatus = noTarget && task.status !== 'DONE'
              ? 'em preparacao'
              : (STATUS_LABEL[task.status] ?? task.status);
            return (
              <li key={task.id} className={`plan-task plan-task--${task.status.toLowerCase()}`}>
                <div className="plan-task__head">
                  <span className="plan-task__title">{taskLabel}</span>
                  <Badge tone={noTarget && task.status !== 'DONE' ? 'warning' : (STATUS_TONE[task.status] ?? 'default')}>
                    {taskStatus}
                  </Badge>
                  <span className="plan-task__count mono">
                    {noTarget ? 'sem meta' : `${task.progressCount}/${task.targetCount}`}
                  </span>
                </div>
                <div
                  className="roadmap-progress roadmap-progress--sm"
                  role="progressbar"
                  aria-valuenow={pct}
                  aria-valuemin={0}
                  aria-valuemax={100}
                  aria-label={`Progresso de ${taskLabel}`}
                >
                  <span className="roadmap-progress__bar" style={{ width: `${pct}%` }} />
                </div>
                <div className="plan-task__actions">
                  <Button size="sm" variant="secondary" onClick={() => onTaskAction(task)}>
                    Abrir
                  </Button>
                  {task.status !== 'DONE' && !noTarget && task.type !== 'COMPLETE_NODE' && (
                    <Button size="sm" variant="ghost" onClick={() => onAdjust(task, 1)}>
                      +1
                    </Button>
                  )}
                </div>
              </li>
            );
          })}
        </ul>
      )}
    </Card>
  );
}
