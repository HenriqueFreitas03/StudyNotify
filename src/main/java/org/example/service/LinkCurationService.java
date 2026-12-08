package org.example.service;

import org.example.entity.RoadmapNode;
import org.example.repository.RoadmapNodeRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Periodic curation of official docs links (docsUrl). Does NOT mutate data; reports broken links.
 */
@Service
public class LinkCurationService {

    private final RoadmapNodeRepository nodeRepository;
    private final boolean enabled;
    private final HttpClient httpClient;

    public LinkCurationService(RoadmapNodeRepository nodeRepository,
                               @Value("${studynotify.curation.link-check-enabled:false}") boolean enabled) {
        this.nodeRepository = nodeRepository;
        this.enabled = enabled;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Scheduled(cron = "${studynotify.curation.link-check-cron:0 0 6 * * SUN}")
    public void scheduledCheck() {
        if (!enabled) return;
        checkAll(); // log-only via return; could be wired to logger/metric
    }

    public Map<String, Object> checkAll() {
        List<RoadmapNode> nodes = nodeRepository.findWithDocsUrl();
        List<Map<String, Object>> broken = new ArrayList<>();
        int ok = 0;
        for (RoadmapNode node : nodes) {
            String url = node.getDocsUrl();
            int status = checkUrl(url);
            if (status >= 200 && status < 400) {
                ok++;
            } else {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("nodeId", node.getId());
                row.put("title", node.getTitle());
                row.put("docsUrl", url);
                row.put("httpStatus", status);
                broken.add(row);
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("checked", nodes.size());
        result.put("ok", ok);
        result.put("broken", broken);
        return result;
    }

    int checkUrl(String url) {
        if (url == null || url.isBlank()) return -1;
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url.trim()))
                    .timeout(Duration.ofSeconds(8))
                    .method("HEAD", HttpRequest.BodyPublishers.noBody())
                    .header("User-Agent", "StudyNotify-LinkCheck/1.0")
                    .build();
            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            int code = response.statusCode();
            // some sites reject HEAD
            if (code == 405 || code == 403) {
                HttpRequest get = HttpRequest.newBuilder(URI.create(url.trim()))
                        .timeout(Duration.ofSeconds(8))
                        .GET()
                        .header("User-Agent", "StudyNotify-LinkCheck/1.0")
                        .build();
                code = httpClient.send(get, HttpResponse.BodyHandlers.discarding()).statusCode();
            }
            return code;
        } catch (Exception e) {
            return -1;
        }
    }
}
