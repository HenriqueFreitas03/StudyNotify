package org.example.controller;

import org.example.entity.Document;
import org.example.service.DocumentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService service;

    public DocumentController(DocumentService service) {
        this.service = service;
    }

    @GetMapping
    public List<Document> list() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Document get(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    @GetMapping("/{id}/text")
    public Map<String, String> text(@PathVariable("id") Long id) {
        Document d = service.findById(id);
        return Map.of("text", d.getExtractedText() == null ? "" : d.getExtractedText());
    }

    @PostMapping("/upload")
    public Document upload(@RequestParam("file") MultipartFile file,
                           @RequestParam(name = "topicId", required = false) Long topicId) throws Exception {
        return service.upload(file, topicId);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
