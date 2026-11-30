package org.example.service;

import org.example.entity.Summary;
import org.jsoup.Jsoup;
import org.jsoup.parser.Parser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SiteIngestionService {

    private final ArticleExtractorService articleExtractor;
    private final SummaryService summaryService;
    private final RssIngestionService rssService;
    private final IngestionTransformationService transformationService;

    public SiteIngestionService(ArticleExtractorService articleExtractor,
                                SummaryService summaryService,
                                RssIngestionService rssService,
                                IngestionTransformationService transformationService) {
        this.articleExtractor = articleExtractor;
        this.summaryService = summaryService;
        this.rssService = rssService;
        this.transformationService = transformationService;
    }

    @Transactional
    public Summary ingest(String url, Long topicId) throws Exception {
        if (url == null || url.isBlank()) throw new IllegalArgumentException("url is required");
        String u = url.trim();
        // detect RSS/Atom
        boolean isFeed = false;
        try {
            org.jsoup.nodes.Document doc = Jsoup.connect(u).timeout(10000).parser(Parser.xmlParser()).get();
            isFeed = !doc.select("item, entry").isEmpty();
        } catch (Exception ignored) {
            isFeed = false;
        }

        if (isFeed) {
            var existing = rssService.findAllSources().stream()
                    .filter(s -> s.getUrl().equals(u)).findFirst().orElse(null);
            var source = existing == null ? rssService.createSource("Feed: " + u, u, topicId) : existing;
            try {
                rssService.fetch(source.getId());
            } catch (Exception e) {
                if (existing == null) rssService.deleteSource(source.getId());
                throw e;
            }
            return null;
        }

        String text = articleExtractor.extract(u);
        var result = transformationService.transform("Conteudo: " + u, text, topicId, u);
        return summaryService.findById(result.summaryId());
    }
}
