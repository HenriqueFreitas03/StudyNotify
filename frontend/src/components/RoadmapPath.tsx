import Badge from './Badge';
import Button from './Button';

export interface RoadmapPathItem {
  id: number;
  title: string;
  sectionTitle: string | null;
  orderIndex: number;
  status: string;
  prerequisiteId: number | null;
  contentStatus: string;
  contentMissing: string[];
  state: string;
  eligible: boolean;
}

export interface RoadmapPathData {
  slug: string;
  title: string;
  currentNodeId: number | null;
  nextNodeId: number | null;
  nodes: RoadmapPathItem[];
}

interface Props {
  path: RoadmapPathData;
  compact?: boolean;
  onSelectNode?: (nodeId: number) => void;
  busy?: boolean;
}

const STATE_LABEL: Record<string, string> = {
  DONE: 'concluido',
  CURRENT: 'voce esta aqui',
  NEXT: 'proximo passo',
  PREPARING: 'em preparacao',
  BLOCKED: 'bloqueado',
  TODO: 'a fazer',
};

const STATE_TONE: Record<string, 'default' | 'info' | 'success' | 'warning' | 'danger'> = {
  DONE: 'success',
  CURRENT: 'info',
  NEXT: 'warning',
  PREPARING: 'warning',
  BLOCKED: 'danger',
  TODO: 'default',
};

/** Mapa visual do caminho da trilha: posicao atual, pre-requisitos e prontidao (Etapa L3). */
export default function RoadmapPath({ path, compact = false, onSelectNode, busy = false }: Props) {
  const nodes = path.nodes;
  const currentIndex = nodes.findIndex((n) => n.id === path.currentNodeId);
  const doneCount = nodes.filter((n) => n.state === 'DONE').length;
  const readyCount = nodes.filter((n) => n.contentStatus === 'READY').length;

  return (
    <section className={`roadmap-path ${compact ? 'roadmap-path--compact' : ''}`} aria-label={`Caminho visual da trilha ${path.title}`}>
      <div className="roadmap-path__head">
        <div>
          <span className="status small">Mapa da trilha</span>
          <h3 className="roadmap-path__title">{path.title}</h3>
        </div>
        <div className="chip-row" style={{ marginTop: 0 }}>
          <Badge tone="success">{doneCount}/{nodes.length} concluidos</Badge>
          <Badge tone={readyCount === nodes.length ? 'success' : 'warning'}>
            {readyCount}/{nodes.length} com conteudo real
          </Badge>
        </div>
      </div>

      {nodes.length === 0 ? (
        <p className="status">Nenhum no de topico nesta trilha.</p>
      ) : (
        <ol className="roadmap-path__list" role="list">
          {nodes.map((node, index) => {
            const state = STATE_LABEL[node.state] ?? node.state;
            const tone = STATE_TONE[node.state] ?? 'default';
            const isCurrent = node.id === path.currentNodeId;
            const isNext = node.id === path.nextNodeId;
            const canStudy = Boolean(onSelectNode) && node.eligible && !isCurrent;
            return (
              <li
                key={node.id}
                className={`roadmap-path__item roadmap-path__item--${node.state.toLowerCase()}`}
                aria-current={isCurrent ? 'step' : undefined}
              >
                <span className="roadmap-path__marker" aria-hidden="true">
                  {node.state === 'DONE' ? '✓' : index + 1}
                </span>
                <div className="roadmap-path__body">
                  <div className="roadmap-path__line">
                    <span className="roadmap-path__name">{node.title}</span>
                    <Badge tone={tone}>{state}</Badge>
                    {isNext && <Badge tone="warning">seguir apos este</Badge>}
                  </div>
                  {node.sectionTitle && (
                    <span className="status small">{node.sectionTitle} · etapa {node.orderIndex}</span>
                  )}
                  {node.contentStatus !== 'READY' && node.contentMissing.length > 0 && (
                    <span className="status small roadmap-path__missing">
                      Em preparacao — falta: {node.contentMissing.join(', ')}
                    </span>
                  )}
                  {node.state === 'BLOCKED' && node.prerequisiteId != null && (
                    <span className="status small">
                      Conclua o pre-requisito (no #{node.prerequisiteId}) antes de avancar.
                    </span>
                  )}
                </div>
                {canStudy && onSelectNode && (
                  <Button
                    size="sm"
                    variant="ghost"
                    disabled={busy}
                    onClick={() => onSelectNode(node.id)}
                    aria-label={`${node.contentStatus === 'READY' ? 'Estudar' : 'Abrir em preparacao'} ${node.title}`}
                  >
                    {node.contentStatus === 'READY' ? 'Estudar' : 'Abrir'}
                  </Button>
                )}
              </li>
            );
          })}
        </ol>
      )}
      {currentIndex >= 0 && (
        <p className="status small">
          Posicao atual: {currentIndex + 1} de {nodes.length} topicos da trilha.
        </p>
      )}
    </section>
  );
}
