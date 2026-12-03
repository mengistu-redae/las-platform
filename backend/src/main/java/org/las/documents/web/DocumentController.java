package org.las.documents.web;

import java.io.IOException;
import java.util.UUID;
import org.las.access.api.RequiresPermission;
import org.las.documents.application.DocumentService;
import org.las.documents.domain.Document;
import org.las.shared.api.CurrentUser;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {

  private final DocumentService documentService;

  public DocumentController(DocumentService documentService) {
    this.documentService = documentService;
  }

  public record UploadedDocument(
      UUID id, String originalFilename, long sizeBytes, String sha256Checksum) {
    static UploadedDocument from(Document d) {
      return new UploadedDocument(d.id(), d.originalFilename(), d.sizeBytes(), d.sha256Checksum());
    }
  }

  @PostMapping
  @RequiresPermission(object = "FRONT_OFFICE", action = "CREATE_EDIT")
  public UploadedDocument upload(@RequestParam("file") MultipartFile file) throws IOException {
    Document document =
        documentService.upload(
            file.getBytes(), file.getOriginalFilename(), file.getContentType(), CurrentUser.id());
    return UploadedDocument.from(document);
  }

  @GetMapping("/{id}")
  public ResponseEntity<ByteArrayResource> download(@PathVariable UUID id) {
    DocumentService.DownloadedDocument downloaded = documentService.download(id);
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(downloaded.contentType()))
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            "attachment; filename=\"" + downloaded.filename() + "\"")
        .body(new ByteArrayResource(downloaded.content()));
  }
}
