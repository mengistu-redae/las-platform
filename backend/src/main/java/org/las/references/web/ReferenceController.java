package org.las.references.web;

import java.util.List;
import org.las.references.application.QrCodeService;
import org.las.references.application.ReferenceService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Staff-side reference endpoints (Section 9.4): scan-to-open and QR images. No public verify
 * endpoint yet — M3 only issues DOCUMENT-type references, which have {@code public_level = NONE}.
 */
@RestController
@RequestMapping("/api/v1/references")
public class ReferenceController {

  private final ReferenceService referenceService;
  private final QrCodeService qrCodeService;

  public ReferenceController(ReferenceService referenceService, QrCodeService qrCodeService) {
    this.referenceService = referenceService;
    this.qrCodeService = qrCodeService;
  }

  public record ResolvedReference(
      String refNo, String refType, String entityType, String entityId, List<String> linkedTo) {}

  @GetMapping("/resolve/{token}")
  public ResponseEntity<ResolvedReference> resolve(@PathVariable String token) {
    return referenceService
        .resolve(token)
        .map(
            reference -> {
              List<String> linkedTo =
                  referenceService.linksOf(reference.id()).stream()
                      .map(
                          link ->
                              "%s:%s (%s)"
                                  .formatted(link.linkedType(), link.linkedId(), link.linkRole()))
                      .toList();
              return new ResolvedReference(
                  reference.refNo(),
                  reference.refType(),
                  reference.entityType(),
                  reference.entityId() == null ? null : reference.entityId().toString(),
                  linkedTo);
            })
        .map(ResponseEntity::ok)
        .orElseGet(() -> ResponseEntity.notFound().build());
  }

  @GetMapping(value = "/{refNo}/qr.png", produces = MediaType.IMAGE_PNG_VALUE)
  public ResponseEntity<byte[]> qrPng(@PathVariable String refNo) {
    return referenceService
        .findByRefNo(refNo)
        .map(reference -> ResponseEntity.ok(qrCodeService.png(reference.qrToken())))
        .orElseGet(() -> ResponseEntity.notFound().build());
  }
}
