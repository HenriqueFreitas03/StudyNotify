package org.example.service;

import org.example.entity.FeedItem;
import org.example.entity.FeedSource;
import org.example.entity.Topic;
import org.example.repository.FeedItemRepository;
import org.example.repository.FeedSourceRepository;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

@Service
public class RssIngestionService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(RssIngestionService.class);

    private final FeedSourceRepository sourceRepository;
    private final FeedItemRepository itemRepository;
    private final TopicService topicService;
    private final IngestionTransformationService transformationService;

    public RssIngestionService(FeedSourceRepository sourceRepository,
                               FeedItemRepository itemRepository,
                               TopicService topicService,
                               IngestionTransformationService transformationService) {
        this.sourceRepository = sourceRepository;
        this.itemRepository = itemRepository;
        this.topicService = topicService;
        this.transformationService = transformationService;
    }

    @jakarta.annotation.PostConstruct
    @org.springframework.transaction.annotation.Transactional
    public void seedOnStartup() {
        try { seedImportantSources(); } catch (Exception ignored) { }
        try { seedStudySources(); } catch (Exception ignored) { }
    }

    public List<FeedSource> findAllSources() {
        return sourceRepository.findAll();
    }

    public FeedSource findSource(Long id) {
        return sourceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("FeedSource not found: " + id));
    }

    @Transactional
    public FeedSource createSource(String name, String url, Long topicId) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("name is required");
        if (url == null || url.isBlank()) throw new IllegalArgumentException("url is required");
        FeedSource s = new FeedSource();
        s.setName(name.trim());
        s.setUrl(url.trim());
        if (topicId != null) s.setTopic(topicService.findById(topicId));
        return sourceRepository.save(s);
    }

    @Transactional
    public void deleteSource(Long id) {
        FeedSource s = findSource(id);
        itemRepository.deleteBySource(s);
        sourceRepository.delete(s);
    }

    public FeedItem findItem(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("FeedItem not found: " + id));
    }

    @Transactional
    public void seedImportantSources() {
        String[][] sources = new String[][] {
            {"Java (Oracle) Blog", "https://blogs.oracle.com/java/rss", null},
            {"Spring Blog", "https://spring.io/blog.atom", null},
            {"GitHub Blog", "https://github.blog/feed/", null}
        };
        java.util.List<FeedSource> existingSources = sourceRepository.findAll();
        java.util.Set<String> existing = (existingSources == null ? java.util.Set.<String>of() : existingSources.stream()
                .map(FeedSource::getUrl).collect(java.util.stream.Collectors.toSet()));
        for (String[] s : sources) {
            if (existing.contains(s[1])) continue;
            createSource(s[0], s[1], null);
            existing.add(s[1]);
        }
    }

    public List<FeedItem> findAllItems() {
        return itemRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public void seedStudySources() {
        String[][] mapping = new String[][] {
            {"Fundamentos de computação, redes e internet", "MDN Web Docs", "https://developer.mozilla.org/en-US/blog/rss.xml"},
            {"Fundamentos de computação, redes e internet", "Cloudflare Blog", "https://blog.cloudflare.com/rss/"},
            {"Linguagem de programação e estrutura de código", "Baeldung", "https://www.baeldung.com/feed/"},
            {"Linguagem de programação e estrutura de código", "Java (Oracle) Blog", "https://blogs.oracle.com/java/rss"},
            {"Bancos de dados e armazenamento", "PostgreSQL News", "https://www.postgresql.org/about/news.rss"},
            {"Construção de APIs e comunicação entre serviços", "Postman Blog", "https://blog.postman.com/feed/"},
            {"Autenticação, autorização e segurança", "OWASP", "https://owasp.org/feed.xml"},
            {"Testes automatizados", "Martin Fowler", "https://martinfowler.com/feed.atom"},
            {"Arquitetura de software e sistemas distribuídos", "InfoQ", "https://feed.infoq.com/"},
            {"DevOps, nuvem e observabilidade", "Docker Blog", "https://www.docker.com/blog/feed/"},
            {"DevOps, nuvem e observabilidade", "Kubernetes", "https://kubernetes.io/feed.xml"}
        };
        java.util.List<FeedSource> existingSources = sourceRepository.findAll();
        java.util.Set<String> existing = (existingSources == null ? java.util.Set.<String>of() : existingSources.stream()
                .map(FeedSource::getUrl).collect(java.util.stream.Collectors.toSet()));
        for (String[] m : mapping) {
            java.util.List<FeedSource> existingForUrl = sourceRepository.findAll().stream()
                    .filter(s -> s.getUrl() != null && s.getUrl().equals(m[2])).toList();
            if (!existingForUrl.isEmpty()) {
                FeedSource ex = existingForUrl.get(0);
                if (ex.getTopic() == null) {
                    java.util.List<org.example.entity.Topic> topics = topicService.findAll();
                    org.example.entity.Topic topic = (topics == null ? java.util.List.<org.example.entity.Topic>of() : topics).stream()
                            .filter(t -> t.getName() != null && t.getName().equalsIgnoreCase(m[0]))
                            .findFirst().orElse(null);
                    if (topic == null) topic = topicService.create(m[0], m[0], "#64748b");
                    ex.setTopic(topic);
                    sourceRepository.save(ex);
                }
                existing.add(m[2]);
                continue;
            }
            java.util.List<org.example.entity.Topic> topics = topicService.findAll();
            org.example.entity.Topic topic = (topics == null ? java.util.List.<org.example.entity.Topic>of() : topics).stream()
                    .filter(t -> t.getName().equalsIgnoreCase(m[0]))
                    .findFirst().orElse(null);
            if (topic == null) {
                topic = topicService.create(m[0], m[0], "#64748b");
            }
            createSource(m[1], m[2], topic.getId());
            existing.add(m[2]);
        }
    }

    public int fetchAll() {
        int total = 0;
        List<FeedSource> sources = sourceRepository.findAll();
        if (sources == null) return 0;
        for (FeedSource s : sources) {
            try {
                total += fetch(s.getId());
            } catch (Exception ignored) {
                // best-effort
            }
        }
        return total;
    }
    @Transactional
    public int fetch(Long sourceId) {
        FeedSource source = findSource(sourceId);
        int created = 0;
        try {
            Document doc = Jsoup.connect(source.getUrl())
                    .userAgent("Mozilla/5.0 (StudyNotify RSS)")
                    .timeout(15000)
                    .parser(org.jsoup.parser.Parser.xmlParser())
                    .get();

            List<Element> entries = doc.select("item");
            if (entries.isEmpty()) entries = doc.select("entry");

            java.util.Set<String> seenLinks = new java.util.HashSet<>();

            for (Element e : entries) {
                String title = text(e, "title");
                if (title.isBlank()) title = "(sem titulo)";

                String link = "";
                Element linkEl = e.selectFirst("link[rel=alternate]");
                if (linkEl == null) linkEl = e.selectFirst("link[href]");
                if (linkEl == null) linkEl = e.selectFirst("link");
                if (linkEl != null) {
                    link = linkEl.hasAttr("href") ? linkEl.attr("href") : linkEl.text();
                }
                if (link.isBlank()) {
                    Element guid = e.selectFirst("guid");
                    if (guid != null) link = guid.text();
                }
                link = link.trim();

                if (link.isBlank() || seenLinks.contains(link) || itemRepository.existsByLink(link)) continue;

                String content = "";
                for (String sel : new String[]{"content|encoded", "description", "summary", "content"}) {
                    Element c = e.selectFirst(sel);
                    if (c != null && !c.text().isBlank()) { content = c.text(); break; }
                }
                // fallback: if content empty use title
                content = org.jsoup.Jsoup.parse(content).text();
                if (content.isBlank()) content = title;

                LocalDateTime published = parseDate(textOr(e, "pubDate", "published", "updated", "dc:date"));

                FeedItem item = new FeedItem();
                item.setSource(source);
                item.setTitle(title.trim());
                item.setLink(link);
                item.setContent(content);
                item.setPublishedAt(published);
                item.setTopic(source.getTopic());
                itemRepository.save(item);
                seenLinks.add(link);

                Long topicId = source.getTopic() == null ? null : source.getTopic().getId();
                try {
                    transformationService.transform(title.trim(), content, topicId, link);
                } catch (Exception ex) {
                    log.warn("Falha ao transformar item do feed {} ({}): {}", sourceId, link, ex.toString());
                }
                created++;
            }
        } catch (Exception ex) {
            throw new RuntimeException("Failed to fetch feed: " + ex.getMessage(), ex);
        }
        return created;
    }

    private static String text(Element parent, String tag) {
        Element el = parent.selectFirst(tag);
        return el == null ? "" : el.text();
    }

    private static String textOr(Element parent, String... tags) {
        for (String t : tags) {
            String v = text(parent, t);
            if (!v.isBlank()) return v;
        }
        return "";
    }

    private static LocalDateTime parseDate(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return java.time.ZonedDateTime.parse(raw.trim(), DateTimeFormatter.RFC_1123_DATE_TIME).toLocalDateTime();
        } catch (DateTimeParseException ignored) { }
        try {
            return java.time.OffsetDateTime.parse(raw.trim()).toLocalDateTime();
        } catch (DateTimeParseException ignored) { }
        return null;
    }
}
