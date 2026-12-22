package org.example.service;

import org.example.dto.NodeCoverage;
import org.example.dto.RoadmapGraph;
import org.example.dto.RoadmapPath;
import org.example.dto.RoadmapProgress;
import org.example.entity.Roadmap;
import org.example.entity.RoadmapNode;
import org.example.entity.Summary;
import org.example.repository.RoadmapNodeRepository;
import org.example.repository.RoadmapRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class RoadmapService {

    public static final String KIND_SECTION = "SECTION";
    public static final String KIND_TOPIC = "TOPIC";
    public static final String STATUS_TODO = "TODO";
    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    public static final String STATUS_DONE = "DONE";

    private final RoadmapRepository roadmapRepository;
    private final RoadmapNodeRepository nodeRepository;
    private final SummaryService summaryService;
    private final ContentCoverageService coverageService;

    public RoadmapService(RoadmapRepository roadmapRepository,
                          RoadmapNodeRepository nodeRepository,
                          SummaryService summaryService,
                          ContentCoverageService coverageService) {
        this.roadmapRepository = roadmapRepository;
        this.nodeRepository = nodeRepository;
        this.summaryService = summaryService;
        this.coverageService = coverageService;
    }

    public List<Roadmap> findAll() {
        List<Roadmap> all = roadmapRepository.findAllByOrderByAreaAscTitleAsc();
        return all == null ? List.of() : all;
    }

    public Roadmap findBySlug(String slug) {
        if (slug == null || slug.isBlank()) throw new IllegalArgumentException("slug is required");
        return roadmapRepository.findBySlugIgnoreCase(slug.trim())
                .orElseThrow(() -> new IllegalArgumentException("Roadmap not found: " + slug));
    }

    @Transactional(readOnly = true)
    public RoadmapGraph getGraph(String slug) {
        Roadmap roadmap = findBySlug(slug);
        List<RoadmapGraph.Node> nodes = nodesOf(roadmap).stream().map(this::toNode).toList();
        return new RoadmapGraph(roadmap.getId(), roadmap.getSlug(), roadmap.getTitle(),
                roadmap.getDescription(), roadmap.getArea(), nodes);
    }

    @Transactional(readOnly = true)
    public RoadmapGraph.Node nextRecommended(String slug) {
        Roadmap roadmap = findBySlug(slug);
        for (RoadmapNode node : topicsOf(roadmap)) {
            if (STATUS_DONE.equals(node.getStatus())) continue;
            RoadmapNode prerequisite = node.getPrerequisite();
            if (prerequisite == null || STATUS_DONE.equals(prerequisite.getStatus())) {
                return toNode(node);
            }
        }
        return null;
    }

    @Transactional(readOnly = true)
    public RoadmapProgress progress(String slug) {
        Roadmap roadmap = findBySlug(slug);
        List<RoadmapNode> all = nodesOf(roadmap);
        List<RoadmapNode> sections = all.stream()
                .filter(n -> KIND_SECTION.equals(n.getKind()))
                .sorted(nodeOrder())
                .toList();
        List<RoadmapNode> topics = topicsOf(roadmap);

        List<RoadmapProgress.Section> sectionProgress = new ArrayList<>();
        Set<Long> grouped = new HashSet<>();
        for (RoadmapNode section : sections) {
            List<RoadmapNode> children = topics.stream()
                    .filter(t -> t.getParent() != null && Objects.equals(t.getParent().getId(), section.getId()))
                    .toList();
            children.forEach(c -> grouped.add(c.getId()));
            sectionProgress.add(sectionProgress(section.getId(), section.getTitle(), children));
        }
        List<RoadmapNode> orphans = topics.stream()
                .filter(t -> !grouped.contains(t.getId()))
                .toList();
        if (!orphans.isEmpty() || sectionProgress.isEmpty()) {
            sectionProgress.add(sectionProgress(null, "Geral", orphans));
        }

        int done = (int) topics.stream().filter(t -> STATUS_DONE.equals(t.getStatus())).count();
        int inProgress = (int) topics.stream().filter(t -> STATUS_IN_PROGRESS.equals(t.getStatus())).count();
        return new RoadmapProgress(roadmap.getSlug(), roadmap.getTitle(), topics.size(), done,
                inProgress, percent(done, topics.size()), sectionProgress);
    }

    @Transactional
    public RoadmapGraph.Node updateNodeStatus(Long id, String status) {
        RoadmapNode node = findNode(id);
        String normalized = normalizeStatus(status);
        if (STATUS_DONE.equals(normalized) && !STATUS_DONE.equals(node.getStatus())) {
            if (coverageService == null) {
                throw new IllegalStateException("Verificacao de conteudo indisponivel");
            }
            NodeCoverage coverage = coverageService.coverageOf(node);
            if (!coverage.isReady()) {
                throw new IllegalArgumentException(
                        "No em preparacao; nao e possivel concluir sem conteudo real. Faltam: "
                                + String.join(", ", coverage.missing()));
            }
        }
        node.setStatus(normalized);
        node.setCompletedAt(STATUS_DONE.equals(normalized) ? LocalDateTime.now() : null);
        return toNode(nodeRepository.save(node));
    }

    /** Caminho ordenado da trilha com posicao atual, pre-requisitos e prontidao (Etapa L3). */
    @Transactional(readOnly = true)
    public RoadmapPath path(String slug, Long currentNodeId) {
        Roadmap roadmap = findBySlug(slug);
        Map<Long, String> sectionTitles = new java.util.HashMap<>();
        for (RoadmapNode node : nodesOf(roadmap)) {
            if (KIND_SECTION.equals(node.getKind())) {
                sectionTitles.put(node.getId(), node.getTitle());
            }
        }
        List<RoadmapNode> topics = topicsOf(roadmap);
        Map<Long, NodeCoverage> byNode = new HashMap<>();
        for (RoadmapNode node : topics) {
            byNode.put(node.getId(), coverageService == null ? null : coverageService.coverageOf(node));
        }
        Long nextId = null;
        for (RoadmapNode node : topics) {
            boolean done = STATUS_DONE.equals(node.getStatus());
            boolean blocked = node.getPrerequisite() != null
                    && !STATUS_DONE.equals(node.getPrerequisite().getStatus());
            NodeCoverage cov = byNode.get(node.getId());
            if (!done && !blocked && cov != null && cov.isReady()) {
                nextId = node.getId();
                break;
            }
        }
        List<RoadmapPath.Item> items = new ArrayList<>();
        for (RoadmapNode node : topics) {
            NodeCoverage cov = byNode.get(node.getId());
            String contentStatus = cov == null ? ContentReadiness.STATUS_EMPTY : cov.contentStatus();
            List<String> missing = cov == null ? List.of("cobertura indisponivel") : cov.missing();
            boolean done = STATUS_DONE.equals(node.getStatus());
            boolean blocked = node.getPrerequisite() != null
                    && !STATUS_DONE.equals(node.getPrerequisite().getStatus());
            String state;
            if (done) state = "DONE";
            else if (Objects.equals(currentNodeId, node.getId())) state = "CURRENT";
            else if (blocked) state = "BLOCKED";
            else if (cov == null || !cov.isReady()) state = "PREPARING";
            else if (Objects.equals(nextId, node.getId())) state = "NEXT";
            else state = "TODO";
            items.add(new RoadmapPath.Item(
                    node.getId(),
                    node.getTitle(),
                    node.getParent() == null ? null : sectionTitles.get(node.getParent().getId()),
                    node.getOrderIndex(),
                    node.getStatus(),
                    node.getPrerequisite() == null ? null : node.getPrerequisite().getId(),
                    contentStatus,
                    missing,
                    state,
                    !done && !blocked
            ));
        }
        return new RoadmapPath(roadmap.getSlug(), roadmap.getTitle(), currentNodeId, nextId, items);
    }

    @Transactional
    public RoadmapGraph.Node createNode(String slug, String title, String description, String kind,
                                        Integer orderIndex, Double hoursEstimated, Long parentId,
                                        Long prerequisiteId, Long summaryId, String docsUrl) {
        Roadmap roadmap = findBySlug(slug);
        if (title == null || title.isBlank()) throw new IllegalArgumentException("title is required");
        String normalizedKind = normalizeKind(kind);
        RoadmapNode parent = parentId == null ? null : findNode(parentId);
        if (parent != null && !Objects.equals(parent.getRoadmap().getId(), roadmap.getId())) {
            throw new IllegalArgumentException("parent does not belong to this roadmap");
        }
        RoadmapNode prerequisite = prerequisiteId == null ? null : findNode(prerequisiteId);
        if (prerequisite != null && !Objects.equals(prerequisite.getRoadmap().getId(), roadmap.getId())) {
            throw new IllegalArgumentException("prerequisite does not belong to this roadmap");
        }
        Summary summary = resolveSummary(summaryId);

        int level = parent != null ? parent.getLevel() + 1
                : (KIND_SECTION.equals(normalizedKind) ? 0 : 1);
        int order = orderIndex != null && orderIndex >= 0
                ? orderIndex
                : (int) nodeRepository.countByRoadmap_Id(roadmap.getId());

        RoadmapNode node = new RoadmapNode();
        node.setRoadmap(roadmap);
        node.setParent(parent);
        node.setPrerequisite(prerequisite);
        node.setSummary(summary);
        node.setTitle(title.trim());
        node.setDescription(description);
        node.setKind(normalizedKind);
        node.setLevel(level);
        node.setOrderIndex(order);
        node.setHoursEstimated(hoursEstimated != null && hoursEstimated >= 0 ? hoursEstimated : 0);
        node.setDocsUrl(docsUrl == null || docsUrl.isBlank() ? null : docsUrl.trim());
        validateNoCycle(node, null);
        return toNode(nodeRepository.save(node));
    }

    @Transactional
    public void deleteNode(Long id) {
        RoadmapNode node = findNode(id);
        List<RoadmapNode> all = nodesOf(node.getRoadmap());
        boolean hasChildren = all.stream()
                .anyMatch(n -> n.getParent() != null && Objects.equals(n.getParent().getId(), id));
        boolean isPrerequisite = all.stream()
                .anyMatch(n -> n.getPrerequisite() != null && Objects.equals(n.getPrerequisite().getId(), id));
        if (hasChildren || isPrerequisite) {
            throw new IllegalArgumentException("node has dependents");
        }
        nodeRepository.delete(node);
    }

    private Summary resolveSummary(Long summaryId) {
        if (summaryId == null) return null;
        try {
            return summaryService.findById(summaryId);
        } catch (IllegalArgumentException e) {
            // resumo deletado/orfao: deixa nulo para fallback por topico na UI/seed
            return null;
        }
    }

    private void validateNoCycle(RoadmapNode node, Long selfId) {
        // rejeita auto-referencia ou ciclo simples na cadeia de pre-requisitos/parent
        Long id = selfId != null ? selfId : node.getId();
        if (id != null) {
            if (node.getParent() != null && Objects.equals(id, node.getParent().getId())) {
                throw new IllegalArgumentException("cycle detected in parent chain");
            }
            if (node.getPrerequisite() != null && Objects.equals(id, node.getPrerequisite().getId())) {
                throw new IllegalArgumentException("cycle detected in prerequisite chain");
            }
        }
        validateChain(node.getParent(), id, true, new HashSet<>());
        validateChain(node.getPrerequisite(), id, false, new HashSet<>());
    }

    private void validateChain(RoadmapNode start, Long selfId, boolean parentChain, Set<Long> seen) {
        RoadmapNode current = start;
        while (current != null) {
            Long currentId = current.getId();
            if (currentId != null) {
                if (selfId != null && Objects.equals(currentId, selfId)) {
                    throw new IllegalArgumentException("cycle detected in roadmap graph");
                }
                if (!seen.add(currentId)) {
                    throw new IllegalArgumentException("cycle detected in roadmap graph");
                }
            }
            RoadmapNode next = parentChain ? current.getParent() : current.getPrerequisite();
            // carrega relacao lazy-safe: ids ja estao no objeto; next pode ser proxy, mas getParent/getPrerequisite acessa propriedade
            current = next;
        }
    }

    private RoadmapNode findNode(Long id) {
        return nodeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("RoadmapNode not found: " + id));
    }

    private List<RoadmapNode> nodesOf(Roadmap roadmap) {
        List<RoadmapNode> nodes = nodeRepository
                .findByRoadmap_IdOrderByLevelAscOrderIndexAscIdAsc(roadmap.getId());
        return nodes == null ? List.of() : nodes;
    }

    private List<RoadmapNode> topicsOf(Roadmap roadmap) {
        return nodesOf(roadmap).stream()
                .filter(n -> KIND_TOPIC.equals(n.getKind()))
                .sorted(nodeOrder())
                .toList();
    }

    private static Comparator<RoadmapNode> nodeOrder() {
        return Comparator.comparingInt(RoadmapNode::getOrderIndex)
                .thenComparingInt(RoadmapNode::getLevel)
                .thenComparing(RoadmapNode::getId, Comparator.nullsLast(Comparator.naturalOrder()));
    }

    private RoadmapProgress.Section sectionProgress(Long id, String title, List<RoadmapNode> nodes) {
        int done = (int) nodes.stream().filter(n -> STATUS_DONE.equals(n.getStatus())).count();
        int inProgress = (int) nodes.stream().filter(n -> STATUS_IN_PROGRESS.equals(n.getStatus())).count();
        return new RoadmapProgress.Section(id, title, nodes.size(), done, inProgress, percent(done, nodes.size()));
    }

    private static double percent(int done, int total) {
        if (total <= 0) return 0.0;
        return Math.round(done * 10000.0 / total) / 100.0;
    }

    private RoadmapGraph.Node toNode(RoadmapNode node) {
        return new RoadmapGraph.Node(
                node.getId(),
                node.getParent() == null ? null : node.getParent().getId(),
                node.getTitle(),
                node.getDescription(),
                node.getKind(),
                node.getOrderIndex(),
                node.getLevel(),
                node.getHoursEstimated(),
                node.getStatus(),
                node.getPrerequisite() == null ? null : node.getPrerequisite().getId(),
                node.getSummary() == null ? null : node.getSummary().getId(),
                node.getTopic() == null ? null : node.getTopic().getId(),
                node.getDocsUrl(),
                node.getCompletedAt() == null ? null : node.getCompletedAt().toString()
        );
    }

    static String normalizeStatus(String status) {
        if (status == null || status.isBlank()) return STATUS_TODO;
        String value = status.trim().toUpperCase().replace('-', '_').replace(' ', '_');
        return switch (value) {
            case STATUS_TODO, STATUS_IN_PROGRESS, STATUS_DONE -> value;
            case "INPROGRESS" -> STATUS_IN_PROGRESS;
            default -> throw new IllegalArgumentException("invalid status: " + status);
        };
    }

    static String normalizeKind(String kind) {
        if (kind == null || kind.isBlank()) return KIND_TOPIC;
        String value = kind.trim().toUpperCase().replace('-', '_').replace(' ', '_');
        return switch (value) {
            case KIND_SECTION, KIND_TOPIC -> value;
            default -> throw new IllegalArgumentException("invalid kind: " + kind);
        };
    }
}

