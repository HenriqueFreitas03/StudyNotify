package org.example.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.entity.Topic;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.InetAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
public class LinkIngestionService {

    private final TopicService topicService;
    private final IngestionTransformationService transformationService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${studynotify.ingestion.search-url-template:}")
    private String searchUrlTemplate;

    public LinkIngestionService(TopicService topicService,
                                IngestionTransformationService transformationService) {
        this.topicService = topicService;
        this.transformationService = transformationService;
    }

    public record LinkRequest(String url, Long topicId, String query, String title) { }

    public record LinkResult(boolean success, Long summaryId, String status, String error, String sourceUrl) { }

    public LinkResult ingest(LinkRequest req) {
        try {
            String url = req == null ? null : req.url();
            Long topicId = req == null ? null : req.topicId();
            Topic topic = null;
            if (topicId != null) {
                try { topic = topicService.findById(topicId); } catch (Exception ignored) { }
            }
            String keyword = (req != null && req.query() != null && !req.query().isBlank())
                    ? req.query().trim()
                    : (topic != null ? topic.getName() : "");

            String targetUrl = (url == null || url.isBlank()) ? null : resolvePlaceholders(url.trim(), keyword);

            // Fallback automatico: se nao houver url, tenta template de busca configurado
            if (targetUrl == null) {
                if (searchUrlTemplate != null && !searchUrlTemplate.isBlank() && keyword != null && !keyword.isBlank()) {
                    targetUrl = resolvePlaceholders(searchUrlTemplate.trim(), keyword);
                } else {
                    return new LinkResult(false, null, "skipped", "no url provided", null);
                }
            }

            validateUrl(targetUrl);

            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();
            HttpRequest request = HttpRequest.newBuilder(URI.create(targetUrl))
                    .timeout(Duration.ofSeconds(20))
                    .header("User-Agent", "StudyNotify-LinkIngestion/1.0")
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,application/json;q=0.8,*/*;q=0.5")
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return new LinkResult(false, null, "error", "HTTP " + response.statusCode(), targetUrl);
            }

            String content = extractContent(response.headers().firstValue("content-type").orElse(""), response.body());
            if (content.isBlank()) {
                return new LinkResult(false, null, "empty", "extracted content empty", targetUrl);
            }

            String title = (req != null && req.title() != null && !req.title().isBlank())
                    ? req.title().trim()
                    : "Conteúdo: " + (topic != null ? topic.getName() : targetUrl);

            var result = transformationService.transform(title, content, topicId, targetUrl);
            return new LinkResult(true, result.summaryId(), "updated", null, targetUrl);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            return new LinkResult(false, null, "error", e.getMessage(), null);
        }
    }

    public List<LinkResult> ingestAll(List<LinkRequest> requests) {
        List<LinkResult> results = new ArrayList<>();
        if (requests == null) return results;
        for (LinkRequest r : requests) {
            try {
                results.add(ingest(r));
            } catch (Exception e) {
                results.add(new LinkResult(false, null, "error", e.getMessage(), (r == null ? null : r.url())));
            }
        }
        return results;
    }

    private String resolvePlaceholders(String url, String keyword) {
        if (url == null) return null;
        String enc = "";
        try { enc = URLEncoder.encode(keyword == null ? "" : keyword, StandardCharsets.UTF_8); } catch (Exception ignored) { }
        return url.replace("{query}", enc).replace("{q}", enc);
    }

    private void validateUrl(String url) {
        if (url == null || url.isBlank()) throw new IllegalArgumentException("url is required");
        URI uri;
        try { uri = new URI(url.trim()); } catch (Exception e) { throw new IllegalArgumentException("invalid url"); }
        String scheme = uri.getScheme();
        if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
            throw new IllegalArgumentException("only http/https allowed");
        }
        String host = uri.getHost();
        if (host == null || host.isBlank()) throw new IllegalArgumentException("host is required");
        String lower = host.toLowerCase();
        if (lower.equals("localhost") || lower.endsWith(".localhost")) {
            throw new IllegalArgumentException("blocked host");
        }
        InetAddress[] addresses;
        try { addresses = InetAddress.getAllByName(host); } catch (Exception e) { throw new IllegalArgumentException("unable to resolve host"); }
        if (addresses == null || addresses.length == 0) throw new IllegalArgumentException("unable to resolve host");
        for (InetAddress addr : addresses) {
            if (addr.isAnyLocalAddress() || addr.isLoopbackAddress() || addr.isLinkLocalAddress() || addr.isSiteLocalAddress()) {
                throw new IllegalArgumentException("blocked private/internal address");
            }
        }
    }

    private String extractContent(String contentType, String body) {
        if (body == null) return "";
        String ct = contentType == null ? "" : contentType.toLowerCase();
        String trimmed = body.trim();
        if (ct.contains("json") || trimmed.startsWith("{") || trimmed.startsWith("[")) {
            return extractJson(trimmed);
        }
        if (ct.contains("xml") || ct.contains("rss") || ct.contains("atom")
                || trimmed.contains("<rss") || trimmed.contains("<feed") || trimmed.contains("<atom")) {
            return extractFeed(trimmed);
        }
        return extractHtml(trimmed);
    }

    private String extractHtml(String body) {
        Document doc = Jsoup.parse(body);
        doc.select("script, style, nav, footer, header, aside, .ads, .advertisement, .menu, .sidebar").remove();
        String title = doc.title();
        String text = doc.body() != null ? doc.body().text() : doc.text();
        return sanitize((title == null || title.isBlank() ? "" : title + "\n\n") + (text == null ? "" : text));
    }

    private String extractFeed(String body) {
        try {
            Document doc = Jsoup.parse(body, "", Parser.xmlParser());
            org.jsoup.select.Elements entries = doc.select("item, entry");
            StringBuilder sb = new StringBuilder();
            int count = 0;
            for (Element e : entries) {
                if (count >= 25) break;
                String title = text(e, "title");
                String content = "";
                for (String sel : new String[]{"content|encoded", "description", "summary", "content"}) {
                    Element c = e.selectFirst(sel);
                    if (c != null && !c.text().isBlank()) { content = c.text(); break; }
                }
                content = Jsoup.parse(content == null ? "" : content).text();
                if (title.isBlank() && content.isBlank()) continue;
                if (!title.isBlank()) sb.append("# ").append(title.trim()).append("\n");
                if (!content.isBlank()) sb.append(content.trim()).append("\n");
                sb.append("\n");
                count++;
            }
            if (sb.length() == 0) {
                return sanitize(doc.text());
            }
            return sanitize(sb.toString());
        } catch (Exception e) {
            return sanitize(Jsoup.parse(body).text());
        }
    }

    private String extractJson(String body) {
        try {
            JsonNode node = objectMapper.readTree(body);
            StringBuilder sb = new StringBuilder();
            collectStrings(node, sb, 0);
            String out = sanitize(sb.toString());
            if (out.isBlank()) out = sanitize(body);
            return out;
        } catch (Exception e) {
            return sanitize(body);
        }
    }

    private void collectStrings(JsonNode node, StringBuilder sb, int depth) {
        if (node == null || depth > 8) return;
        if (node.isTextual()) {
            String v = node.asText();
            if (v != null && !v.isBlank()) {
                if (sb.length() > 0) sb.append("\n");
                sb.append(v.trim());
            }
            return;
        }
        if (node.isArray()) {
            for (JsonNode n : node) {
                collectStrings(n, sb, depth + 1);
                if (sb.length() > 120000) return;
            }
            return;
        }
        if (node.isObject()) {
            node.fields().forEachRemaining(f -> {
                String key = f.getKey() == null ? "" : f.getKey().toLowerCase();
                JsonNode val = f.getValue();
                if (val != null && val.isTextual()) {
                    String v = val.asText();
                    if (v != null && !v.isBlank()) {
                        if (sb.length() > 0) sb.append("\n");
                        sb.append(v.trim());
                    }
                } else {
                    collectStrings(val, sb, depth + 1);
                }
            });
        }
    }

    private static String text(Element parent, String tag) {
        Element el = parent.selectFirst(tag);
        return el == null ? "" : el.text();
    }

    private String sanitize(String input) {
        if (input == null) return "";
        String s = input;
        // remove ANSI CSI sequences
        s = s.replaceAll("\u001B\\[[0-9;?]*[ -/]*[@-~]", "");
        // remove OSC sequences
        s = s.replaceAll("\u001B\\][^\u0007]*\u0007", "");
        // remove control chars except \n \t \r
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\n' || c == '\t' || c == '\r' || c >= ' ') {
                sb.append(c);
            }
        }
        s = sb.toString();
        // normalize UTF-8 roundtrip
        s = new String(s.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);
        // collapse excessive blank lines
        s = s.replaceAll("\n{3,}", "\n\n");
        s = s.trim();
        if (s.length() > 200000) {
            s = s.substring(0, 200000) + "\n\n...[truncated]";
        }
        return s;
    }
}
