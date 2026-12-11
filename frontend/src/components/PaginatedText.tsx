import { useEffect, useMemo, useState } from 'react';
import Button from './Button';

interface PaginatedTextProps {
  text: string;
  charsPerPage?: number;
  emptyLabel?: string;
  initialPage?: number;
  onPageChange?: (page: number, totalPages: number) => void;
  onComplete?: () => void;
  completeLabel?: string;
  completeDisabled?: boolean;
}

function splitIntoPages(text: string, limit: number): string[] {
  if (!text) return [];
  const pages: string[] = [];
  let rest = text;

  while (rest.length > limit) {
    let cut = rest.lastIndexOf('\n\n', limit);
    if (cut < limit * 0.5) cut = rest.lastIndexOf('\n', limit);
    if (cut < limit * 0.5) cut = rest.lastIndexOf(' ', limit);
    if (cut <= 0) cut = limit;
    pages.push(rest.slice(0, cut).trimEnd());
    rest = rest.slice(cut).trimStart();
  }

  if (rest.length > 0) pages.push(rest);
  return pages;
}

export default function PaginatedText({
  text,
  charsPerPage = 4000,
  emptyLabel = 'Nenhum texto para exibir.',
  initialPage,
  onPageChange,
  onComplete,
  completeLabel = 'Concluir leitura',
  completeDisabled = false,
}: PaginatedTextProps) {
  const pages = useMemo(() => splitIntoPages(text, charsPerPage), [text, charsPerPage]);
  const [page, setPage] = useState(1);

  useEffect(() => {
    setPage(Math.max(1, initialPage ?? 1));
  }, [text, charsPerPage, initialPage]);

  if (!text) return <p className="status">{emptyLabel}</p>;

  const total = pages.length;
  const safePage = Math.min(Math.max(page, 1), total);
  const current = pages[safePage - 1] ?? '';
  const chars = text.length.toLocaleString('pt-BR');

  function goTo(next: number) {
    const clamped = Math.min(Math.max(1, next), total);
    setPage(clamped);
    onPageChange?.(clamped, total);
  }

  return (
    <div className="reader">
      <div className="reader__viewport">
        <p className="reader__text">{current}</p>
      </div>
      <div className="reader__pager">
        {total > 1 ? (
          <>
            <Button variant="ghost" size="sm" onClick={() => goTo(safePage - 1)} disabled={safePage <= 1}>
              ← Anterior
            </Button>
            <span className="reader__indicator mono">
              Página {safePage} de {total}
            </span>
            <Button variant="ghost" size="sm" onClick={() => goTo(safePage + 1)} disabled={safePage >= total}>
              Próxima →
            </Button>
          </>
        ) : (
          <span className="reader__indicator mono">{chars} caracteres</span>
        )}
        {onComplete && (
          <Button size="sm" onClick={onComplete} disabled={completeDisabled}>
            {completeLabel}
          </Button>
        )}
      </div>
    </div>
  );
}
