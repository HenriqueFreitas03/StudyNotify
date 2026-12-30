"""Biblioteca deterministica e offline para gerar o catalogo versionado de nos (Etapa M2).

Sem LLM, sem rede: os dados tecnicos ficam versionados em scripts/lot_*.py e o
resultado	e gravado em src/main/resources/content/nodes/<slug>.json.
"""

from __future__ import annotations

import json
import re
import unicodedata
from dataclasses import dataclass, field
from pathlib import Path
from typing import Sequence

CCS_SECTIONS = [
    "Visao geral",
    "Conceitos-chave",
    "Funcionamento interno",
    "Exemplo pratico",
    "Boas praticas",
    "Erros comuns",
    "Pontos-chave de revisao",
    "Referencias",
]

CATALOG_MARKER = "<!-- node-pack:v1 -->"
ROOT = Path(__file__).resolve().parent.parent
OUT_DIR = ROOT / "src" / "main" / "resources" / "content" / "nodes"


def normalize(text: str) -> str:
    decomposed = unicodedata.normalize("NFD", text or "")
    stripped = "".join(c for c in decomposed if unicodedata.category(c) != "Mn")
    return re.sub(r"[^a-zA-Z0-9]+", " ", stripped).strip().lower()


@dataclass(frozen=True)
class Question:
    text: str
    correct: str
    distractors: tuple[str, str, str]
    explanation: str
    difficulty: str = "MEDIUM"
    category: str = "conteudo-do-no"
    correct_index: int = 0


@dataclass(frozen=True)
class Flashcard:
    front: str
    back: str
    difficulty: str = "MEDIUM"
    category: str = "conteudo-do-no"


@dataclass(frozen=True)
class Exercise:
    title: str
    description: str
    starter_code: str
    solution: str
    difficulty: str = "MEDIUM"
    category: str = "pratica-guiada"


@dataclass(frozen=True)
class NodePack:
    roadmap_slug: str
    title: str
    docs_url: str
    overview: str
    concepts: tuple[tuple[str, str], ...]
    mechanism: str
    example: str
    practices: tuple[str, ...]
    pitfalls: tuple[str, ...]
    review: tuple[str, ...]
    references: tuple[str, ...]
    questions: tuple[Question, ...]
    flashcards: tuple[Flashcard, ...]
    exercises: tuple[Exercise, ...]

    def sections(self) -> dict[str, str]:
        return {
            "Visao geral": self.overview.strip(),
            "Conceitos-chave": "\n".join(f"- **{term}**: {definition}" for term, definition in self.concepts),
            "Funcionamento interno": self.mechanism.strip(),
            "Exemplo pratico": self.example.strip(),
            "Boas praticas": "\n".join(f"{i}. {item}" for i, item in enumerate(self.practices, 1)),
            "Erros comuns": "\n".join(f"- {item}" for item in self.pitfalls),
            "Pontos-chave de revisao": "\n".join(f"- [ ] {item}" for item in self.review),
            "Referencias": "\n".join(f"- {item}" for item in self.references),
        }

    def to_dict(self) -> dict:
        sections = self.sections()
        for section in CCS_SECTIONS:
            body = sections[section]
            clean = re.sub(r"(?s)<!--.*?-->", "", body)
            clean = re.sub(r"(?m)^\s*#+\s+.*$", "", clean)
            clean = re.sub(r"\s+", " ", clean).strip()
            assert len(clean) >= 200, f"{self.title}/{section}: corpo com {len(clean)} chars (<200)"
        assert sum(len(self.sections()[s]) for s in CCS_SECTIONS) >= 2500, f"{self.title}: total <2500"
        assert len(self.concepts) >= 4
        assert len(self.practices) >= 4
        assert len(self.pitfalls) >= 4
        assert len(self.review) >= 4
        assert len(self.references) >= 3
        assert len(self.questions) >= 8, f"{self.title}: questoes <8"
        assert len(self.flashcards) >= 5, f"{self.title}: flashcards <5"
        assert len(self.exercises) >= 2, f"{self.title}: exercicios <2"
        assert self.docs_url.startswith("https://")

        options_seen: set[str] = set()
        for q in self.questions:
            opts = [q.correct, *q.distractors]
            assert len(set(normalize(o) for o in opts)) == 4, f"{self.title}: opcoes duplicadas em {q.text}"
            assert len(set(opts)) == 4, f"{self.title}: opcoes identicas"
            assert all(0 < len(o) <= 500 for o in opts), f"{self.title}:<option> fora do limite"
            assert 0 < len(q.text) <= 2000, f"{self.title}: texto da questao fora do limite"
            assert len(q.explanation.strip()) >= 40, f"{self.title}: explicacao curta"
            # Nenhum distrator e a resposta correta de outra questao do mesmo no.
            options_seen.add(normalize(q.correct))
        for q in self.questions:
            for d in q.distractors:
                assert normalize(d) not in options_seen, f"{self.title}: distrator e resposta correta: {d}"
        for f in self.flashcards:
            assert f.front.strip() and f.back.strip() and len(f.back.strip()) >= 25
        for e in self.exercises:
            assert e.title.strip() and e.description.strip() and len(e.description.strip()) >= 50
            assert e.starter_code.strip() and e.solution.strip()

        return {
            "title": self.title,
            "roadmapSlug": self.roadmap_slug,
            "docsUrl": self.docs_url,
            "sections": sections,
            "questions": [
                {
                    "text": q.text,
                    "options": [q.correct, *q.distractors],
                    "correctIndex": q.correct_index,
                    "explanation": q.explanation,
                    "difficulty": q.difficulty,
                    "category": q.category,
                }
                for q in self.questions
            ],
            "flashcards": [
                {"front": f.front, "back": f.back, "difficulty": f.difficulty, "category": f.category}
                for f in self.flashcards
            ],
            "exercises": [
                {
                    "title": e.title,
                    "description": e.description,
                    "starterCode": e.starter_code,
                    "solution": e.solution,
                    "difficulty": e.difficulty,
                    "category": e.category,
                }
                for e in self.exercises
            ],
        }


def q(text: str, correct: str, d1: str, d2: str, d3: str, explanation: str,
      difficulty: str = "MEDIUM") -> Question:
    return Question(text, correct, (d1, d2, d3), explanation, difficulty)


def f(front: str, back: str, difficulty: str = "MEDIUM") -> Flashcard:
    return Flashcard(front, back, difficulty)


def e(title: str, description: str, starter: str, solution: str,
      category: str = "pratica-guiada", difficulty: str = "MEDIUM") -> Exercise:
    return Exercise(title, description, starter, solution, difficulty, category)


def load_macro_signatures() -> set[str]:
    path = ROOT / "src" / "main" / "resources" / "content" / "macro-signatures.txt"
    return {normalize(line) for line in path.read_text(encoding="utf-8").splitlines()
            if line.strip() and not line.startswith("#")}


def write_catalog(packs: Sequence[NodePack]) -> dict[str, int]:
    macro = load_macro_signatures()
    seen_texts: dict[str, str] = {}
    by_slug: dict[str, list[dict]] = {}
    for pack in packs:
        data = pack.to_dict()
        key_title = normalize(pack.title)
        assert key_title not in seen_texts, f"titulo duplicado: {pack.title}"
        seen_texts[key_title] = f"title:{pack.title}"

        def register(text: str, kind: str) -> None:
            k = normalize(text)
            assert k and k not in macro, f"colisao macro ({kind}) em {pack.title}: {text}"
            if k in seen_texts:
                raise AssertionError(f"colisao cruzada ({kind}) em {pack.title}: {text} == {seen_texts[k]}")
            seen_texts[k] = f"{kind}:{pack.title}"

        for question in data["questions"]:
            register(question["text"], "question")
        for card in data["flashcards"]:
            register(card["front"], "flashcard")
        for ex in data["exercises"]:
            register(ex["title"], "exercise")
        by_slug.setdefault(pack.roadmap_slug, []).append(data)

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    counts: dict[str, int] = {}
    for slug, items in by_slug.items():
        items.sort(key=lambda item: item["title"])
        (OUT_DIR / f"{slug}.json").write_text(
            json.dumps(items, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        counts[slug] = len(items)
    return counts
