import { useCallback, useEffect, useMemo, useState } from 'react';
import { api } from './api';
import Badge from './components/Badge';
import Button from './components/Button';
import Card from './components/Card';
import EmptyState from './components/EmptyState';
import Modal from './components/Modal';
import RoadmapPath, { type RoadmapPathData } from './components/RoadmapPath';
import Tabs from './components/Tabs';

export interface RoadmapSummary {
  id: number;
  slug: string;
  title: string;
  description?: string;
  area?: string;
}

export interface RoadmapNode {
  id: number;
  parentId: number | null;
  title: string;
  description?: string;
  kind: string;
  orderIndex: number;
  level: number;
  hoursEstimated: number;
  status: string;
  prerequisiteId: number | null;
  summaryId: number | null;
  topicId?: number | null;
  docsUrl: string | null;
  completedAt: string | null;
}

export interface NodeCoverage {
  nodeId: number;
  roadmapSlug: string;
  nodeTitle: string;
  topicId?: number | null;
  topicName?: string | null;
  summaryId: number | null;
  summaryComplete: boolean;
  questions: number;
  flashcards: number;
  exercises: number;
  docsUrl: string | null;
  hasDocsUrl: boolean;
  complete: boolean;
  missing: string[];
  contentStatus?: string;
  realQuestions?: number;
  realFlashcards?: number;
  realExercises?: number;
}

export interface CoverageReportRow {
  roadmapSlug: string;
  nodesTotal: number;
  nodesComplete: number;
  minQuestions: number;
  minFlashcards: number;
  minExercises: number;
}

export interface RoadmapGraph {
  id: number;
  slug: string;
  title: string;
  description?: string;
  area?: string;
  nodes: RoadmapNode[];
}

export interface RoadmapSectionProgress {
  id: number | null;
  title: string;
  totalNodes: number;
  doneNodes: number;
  inProgressNodes: number;
  percent: number;
}

export interface RoadmapProgress {
  slug: string;
  title: string;
  totalNodes: number;
  doneNodes: number;
  inProgressNodes: number;
  percent: number;
  sections: RoadmapSectionProgress[];
}

interface Props {
  onOpenSummary: (summaryId: number, title: string, docsUrl?: string) => void;
  onStudyNode?: (roadmapSlug: string, nodeId?: number) => void;
}

const STATUS_LABEL: Record<string, string> = {
  TODO: 'a fazer',
  IN_PROGRESS: 'em andamento',
  DONE: 'concluido',
};

const STATUS_TONE: Record<string, 'default' | 'info' | 'success'> = {
  TODO: 'default',
  IN_PROGRESS: 'info',
  DONE: 'success',
};

function percentOf(nodes: RoadmapNode[]): number {
  if (nodes.length === 0) return 0;
  const done = nodes.filter((n) => n.status === 'DONE').length;
  return Math.round((done * 10000) / nodes.length) / 100;
}

export default function RoadmapView({ onOpenSummary, onStudyNode }: Props) {
  const [roadmaps, setRoadmaps] = useState<RoadmapSummary[]>([]);
  const [slug, setSlug] = useState('');
  const [graph, setGraph] = useState<RoadmapGraph | null>(null);
  const [progress, setProgress] = useState<RoadmapProgress | null>(null);
  const [next, setNext] = useState<RoadmapNode | null>(null);
  const [path, setPath] = useState<RoadmapPathData | null>(null);
  const [coverage, setCoverage] = useState<Record<number, NodeCoverage>>({});
  const [thresholds, setThresholds] = useState({ minQuestions: 8, minFlashcards: 5, minExercises: 2 });
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const loadRoadmaps = useCallback(async () => {
    try {
      const data = await api<RoadmapSummary[]>('/api/roadmaps');
      setRoadmaps(data);
      setSlug((current) => {
        if (current) return current;
        return data.find((r) => r.slug === 'backend')?.slug ?? data[0]?.slug ?? '';
      });
    } catch {
      setError('Falha ao carregar as trilhas.');
    }
  }, []);

  const loadGraph = useCallback(async (target: string) => {
    if (!target) return;
    setLoading(true);
    setError('');
    try {
      const [g, p, n, coverageData, report, pathData] = await Promise.all([
        api<RoadmapGraph>(`/api/roadmaps/${target}`),
        api<RoadmapProgress>(`/api/roadmaps/${target}/progress`).catch(() => null),
        api<RoadmapNode | null>(`/api/roadmaps/${target}/next`).catch(() => null),
        api<NodeCoverage[]>(`/api/content/coverage/nodes?slug=${encodeURIComponent(target)}`).catch(() => []),
        api<CoverageReportRow[]>('/api/content/coverage/nodes/report').catch(() => []),
        api<RoadmapPathData>(`/api/roadmaps/${target}/path`).catch(() => null),
      ]);
      setGraph(g);
      setProgress(p);
      setNext(n ?? null);
      setPath(pathData);
      const map: Record<number, NodeCoverage> = {};
      for (const c of coverageData) map[c.nodeId] = c;
      setCoverage(map);
      const row = report.find((r) => r.roadmapSlug === target);
      setThresholds(row ? {
        minQuestions: row.minQuestions,
        minFlashcards: row.minFlashcards,
        minExercises: row.minExercises,
      } : { minQuestions: 8, minFlashcards: 5, minExercises: 2 });
    } catch {
      setGraph(null);
      setProgress(null);
      setNext(null);
      setPath(null);
      setError('Falha ao carregar o roadmap.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadRoadmaps();
  }, [loadRoadmaps]);

  useEffect(() => {
    if (slug) loadGraph(slug);
  }, [slug, loadGraph]);

  const selected = useMemo(
    () => graph?.nodes.find((n) => n.id === selectedId) ?? null,
    [graph, selectedId]
  );
  const selectedCov = selected ? coverage[selected.id] : undefined;
  const selectedReady = selectedCov ? selectedCov.contentStatus === 'READY' : true;

  const groups = useMemo(() => {
    if (!graph) return [];
    const sections = graph.nodes
      .filter((n) => n.kind === 'SECTION')
      .sort((a, b) => a.orderIndex - b.orderIndex);
    const topics = graph.nodes
      .filter((n) => n.kind === 'TOPIC')
      .sort((a, b) => a.orderIndex - b.orderIndex);
    if (sections.length === 0) {
      return [{ section: null as RoadmapNode | null, topics }];
    }
    const result = sections.map((section) => ({
      section: section as RoadmapNode | null,
      topics: topics.filter((t) => t.parentId === section.id),
    }));
    const ungrouped = topics.filter((t) => !sections.some((s) => s.id === t.parentId));
    if (ungrouped.length > 0) {
      result.push({ section: null, topics: ungrouped });
    }
    return result;
  }, [graph]);

  const sectionProgressById = useMemo(() => {
    const map = new Map<number | null, RoadmapSectionProgress>();
    for (const section of progress?.sections ?? []) {
      map.set(section.id, section);
    }
    return map;
  }, [progress]);

  async function setNodeStatus(node: RoadmapNode, status: string) {
    setError('');
    try {
      await api(`/api/roadmaps/nodes/${node.id}/status`, {
        method: 'PUT',
        body: JSON.stringify({ status }),
      });
      await loadGraph(slug);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Falha ao atualizar o status do topico.');
    }
  }

  function openSummary(node: RoadmapNode) {
    if (!node.summaryId) return;
    onOpenSummary(node.summaryId, node.title, node.docsUrl ?? undefined);
    setSelectedId(null);
  }

  return (
    <>
      <Card>
        <div className="card__head">
          <h2 className="card__title">Roadmap de Estudos</h2>
          <Badge tone="info">
            {progress ? `${progress.percent.toFixed(0)}% concluido` : 'carregando'}
          </Badge>
        </div>

        {roadmaps.length > 0 && (
          <Tabs
            items={roadmaps.map((r) => ({ id: r.slug, label: r.title }))}
            active={slug}
            onChange={setSlug}
            label="Trilhas de estudo"
          />
        )}

        {progress && (
          <div className="roadmap-overview">
            <span className="status">
              {progress.doneNodes}/{progress.totalNodes} topicos concluidos
              {progress.inProgressNodes > 0
                ? ` - ${progress.inProgressNodes} em andamento`
                : ''}
            </span>
            <div
              className="roadmap-progress"
              role="progressbar"
              aria-valuenow={progress.percent}
              aria-valuemin={0}
              aria-valuemax={100}
              aria-label="Progresso da trilha"
            >
              <span className="roadmap-progress__bar" style={{ width: `${progress.percent}%` }} />
            </div>
          </div>
        )}

        {path && onStudyNode && (
          <RoadmapPath
            path={path}
            onSelectNode={(nodeId) => onStudyNode(slug, nodeId)}
          />
        )}

        {error && <p className="status status--err">{error}</p>}
        {loading && <p className="status">Carregando roadmap...</p>}

        {!loading && graph && graph.nodes.length > 0 && (
          <div className="roadmap">
            {groups.map((group, index) => {
              const computed = group.section
                ? sectionProgressById.get(group.section.id)
                : null;
              const percent = computed?.percent ?? percentOf(group.topics);
              const done = computed?.doneNodes ?? group.topics.filter((t) => t.status === 'DONE').length;
              return (
                <section key={group.section?.id ?? `geral-${index}`} className="roadmap-section">
                  <div className="roadmap-section__head">
                    <h3 className="roadmap-section__title">
                      {group.section?.title ?? 'Geral'}
                    </h3>
                    <span className="roadmap-section__meta">
                      {done}/{group.topics.length}
                    </span>
                  </div>
                  <div
                    className="roadmap-progress roadmap-progress--sm"
                    role="progressbar"
                    aria-valuenow={percent}
                    aria-valuemin={0}
                    aria-valuemax={100}
                    aria-label={`Progresso de ${group.section?.title ?? 'Geral'}`}
                  >
                    <span className="roadmap-progress__bar" style={{ width: `${percent}%` }} />
                  </div>

                  <div
                    className="roadmap-track"
                    role="list"
                    aria-label={`Topicos de ${group.section?.title ?? 'Geral'}`}
                    onKeyDown={(e) => {
                      const keys = ['ArrowDown','ArrowUp','Home','End'];
                      if (!keys.includes(e.key)) return;
                      const buttons = Array.from(e.currentTarget.querySelectorAll<HTMLButtonElement>('button.roadmap-node'));
                      const idx = buttons.indexOf(document.activeElement as HTMLButtonElement);
                      if (idx < 0 && (e.key === 'ArrowDown' || e.key === 'Home')) { e.preventDefault(); buttons[0]?.focus(); return; }
                      if (idx < 0) return;
                      e.preventDefault();
                      if (e.key === 'ArrowDown') buttons[Math.min(buttons.length - 1, idx + 1)]?.focus();
                      if (e.key === 'ArrowUp') buttons[Math.max(0, idx - 1)]?.focus();
                      if (e.key === 'Home') buttons[0]?.focus();
                      if (e.key === 'End') buttons[buttons.length - 1]?.focus();
                    }}
                  >
                    {group.topics.map((node) => {
                      const isNext = next?.id === node.id;
                      const cov = coverage[node.id];
                      const preparing = cov ? cov.contentStatus !== 'READY' : false;
                      return (
                        <button
                          key={node.id}
                          type="button"
                          role="listitem"
                          className={`roadmap-node roadmap-node--${node.status.toLowerCase()} ${
                            isNext ? 'is-next' : ''
                          }`}
                          onClick={() => setSelectedId(node.id)}
                          onKeyDown={(e) => {
                            if (e.key === 'Enter' || e.key === ' ') {
                              e.preventDefault();
                              setSelectedId(node.id);
                            }
                          }}
                          aria-label={`${node.title} (${STATUS_LABEL[node.status] ?? node.status})${isNext ? ', proximo recomendado' : ''}${preparing ? ', em preparacao' : ''}`}
                          aria-current={isNext ? 'true' : undefined}
                        >
                          <span className="roadmap-node__dot" aria-hidden="true" />
                          <span className="roadmap-node__body">
                            <span className="roadmap-node__title">{node.title}</span>
                            {node.description && (
                              <span className="roadmap-node__desc">{node.description}</span>
                            )}
                          </span>
                          <span className="roadmap-node__meta">
                            {isNext && <Badge tone="warning">proximo</Badge>}
                            {preparing && <Badge tone="warning">em preparacao</Badge>}
                            <Badge tone={STATUS_TONE[node.status] ?? 'default'}>
                              {STATUS_LABEL[node.status] ?? node.status}
                            </Badge>
                          </span>
                        </button>
                      );
                    })}
                  </div>
                </section>
              );
            })}
          </div>
        )}

        {!loading && (!graph || graph.nodes.length === 0) && (
          <EmptyState
            title="Roadmap vazio"
            description="Nenhum topico disponivel para esta trilha."
          />
        )}
      </Card>

      <Modal
        open={selected !== null}
        title={selected?.title ?? 'Topico'}
        subtitle={graph?.title}
        onClose={() => setSelectedId(null)}
        footer={
          selected ? (
            <div className="form-row">
              <Button onClick={() => openSummary(selected)} disabled={!selected.summaryId}>
                Abrir conteudo
              </Button>
              {onStudyNode && selected.status !== 'DONE' && (
                <Button variant="secondary" onClick={() => onStudyNode(slug, selected.id)}>
                  {selectedReady ? 'Estudar no plano do dia' : 'Abrir no plano do dia'}
                </Button>
              )}
              {selected.status !== 'IN_PROGRESS' && (
                <Button variant="secondary" onClick={() => setNodeStatus(selected, 'IN_PROGRESS')}>
                  Em andamento
                </Button>
              )}
              {selected.status !== 'DONE' ? (
                <Button onClick={() => setNodeStatus(selected, 'DONE')} disabled={!selectedReady}>
                  Concluir
                </Button>
              ) : (
                <Button variant="secondary" onClick={() => setNodeStatus(selected, 'TODO')}>
                  Reabrir
                </Button>
              )}
            </div>
          ) : undefined
        }
      >
        {selected && (
          <>
            <div className="chip-row">
              <Badge tone={STATUS_TONE[selected.status] ?? 'default'}>
                {STATUS_LABEL[selected.status] ?? selected.status}
              </Badge>
              {next?.id === selected.id && <Badge tone="warning">proximo recomendado</Badge>}
              <Badge tone={selectedReady ? 'success' : 'warning'}>
                {selectedReady ? 'conteudo real pronto' : 'em preparacao'}
              </Badge>
              <span className="chip">
                <strong>{selected.hoursEstimated}</strong>h estimadas
              </span>
            </div>
            <p className="prose">{selected.description || 'Sem descricao.'}</p>
            {!selectedReady && (
              <p className="status status--warn" role="status">
                Este no nao pode ser concluido enquanto o conteudo real estiver pendente
                {selectedCov?.missing.length ? `: ${selectedCov.missing.join(', ')}.` : '.'}
              </p>
            )}
            {(() => {
              const cov = selectedCov;
              if (!cov) return null;
              const realQ = cov.realQuestions ?? cov.questions;
              const realF = cov.realFlashcards ?? cov.flashcards;
              const realE = cov.realExercises ?? cov.exercises;
              const steps = [
                { label: `Resumo CCS real${cov.summaryComplete ? '' : ' (pendente)'}`, done: cov.summaryComplete, count: null as number | null },
                { label: `Questoes reais (${realQ}/${thresholds.minQuestions})`, done: realQ >= thresholds.minQuestions, count: realQ },
                { label: `Exercicios reais (${realE}/${thresholds.minExercises})`, done: realE >= thresholds.minExercises, count: realE },
                { label: `Flashcards reais (${realF}/${thresholds.minFlashcards})`, done: realF >= thresholds.minFlashcards, count: realF },
                { label: cov.hasDocsUrl ? 'Docs oficiais' : 'Docs oficiais (ausente)', done: cov.hasDocsUrl, count: null },
                { label: 'No concluido', done: selected.status === 'DONE', count: null },
              ];
              return (
                <div className="stepper" aria-label="Trilha deste tema">
                  <span className="status small">Trilha deste tema</span>
                  {steps.map((step) => (
                    <span
                      key={step.label}
                      className={`stepper__item ${step.done ? 'is-done' : (step.count ?? 0) > 0 ? 'is-partial' : ''}`}
                    >
                      <span className="stepper__dot" aria-hidden="true" />
                      {step.label}
                    </span>
                  ))}
                </div>
              );
            })()}
            {!selected.summaryId && (
              <p className="status">Conteudo em preparacao para este topico.</p>
            )}
            {path && path.nextNodeId != null && path.nextNodeId !== selected.id && (
              <p className="status small">
                Proximo passo sugerido apos este: {path.nodes.find((n) => n.id === path.nextNodeId)?.title ?? `#${path.nextNodeId}`}
              </p>
            )}
            {selected.docsUrl && (
              <p className="status">
                <a href={selected.docsUrl} target="_blank" rel="noreferrer">
                  Documentacao oficial
                </a>
              </p>
            )}
          </>
        )}
      </Modal>
    </>
  );
}