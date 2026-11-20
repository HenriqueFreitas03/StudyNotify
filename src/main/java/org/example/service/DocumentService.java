package org.example.service;

import org.example.entity.Document;
import org.example.entity.Topic;
import org.example.repository.DocumentRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Service
public class DocumentService {

    private final DocumentRepository repository;
    private final TopicService topicService;
    private final Path storageDir = Paths.get("./data/uploads");

    public DocumentService(DocumentRepository repository, TopicService topicService) {
        this.repository = repository;
        this.topicService = topicService;
        try { Files.createDirectories(storageDir); } catch (IOException ignored) { }
    }

    public List<Document> findAll() {
        return repository.findAll();
    }

    public Document findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Document not found: " + id));
    }

    @Transactional
    public Document upload(MultipartFile file, Long topicId) throws IOException {
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String storedName = UUID.randomUUID() + "_" + original.replaceAll("[^a-zA-Z0-9._-]", "_");
        Path target = storageDir.resolve(storedName);
        Files.copy(file.getInputStream(), target);

        Document doc = new Document();
        doc.setFilename(original);
        doc.setContentType(file.getContentType());
        doc.setStoragePath(target.toString());
        if (topicId != null) doc.setTopic(topicService.findById(topicId));
        doc.setExtractedText(extractText(target, file.getContentType(), original));
        return repository.save(doc);
    }

    @Transactional
    public void delete(Long id) {
        Document doc = findById(id);
        try { Files.deleteIfExists(Paths.get(doc.getStoragePath())); } catch (IOException ignored) { }
        repository.deleteById(id);
    }

    private String extractText(Path path, String contentType, String filename) {
        String lower = filename.toLowerCase();
        try {
            if (lower.endsWith(".pdf")) {
                try (PDDocument pdf = PDDocument.load(path.toFile())) {
                    return new PDFTextStripper().getText(pdf);
                }
            }
            return Files.readString(path);
        } catch (Exception e) {
            return "Erro ao extrair texto: " + e.getMessage();
        }
    }
}
