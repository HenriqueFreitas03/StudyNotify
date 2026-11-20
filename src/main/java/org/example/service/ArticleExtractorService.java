package org.example.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Service
public class ArticleExtractorService {

    public String extract(String url) throws IOException {
        Document doc = Jsoup.connect(url)
                .userAgent("Mozilla/5.0 (StudyNotify)")
                .timeout(15000)
                .get();
        // remove scripts/styles/nav/footer
        doc.select("script, style, nav, footer, header, aside, .ads, .advertisement").remove();
        String title = doc.title();
        String body = doc.body() != null ? doc.body().text() : "";
        return (title.isBlank() ? "" : title + "\n\n") + body;
    }
}
