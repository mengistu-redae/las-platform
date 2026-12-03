package org.las.documents.application;

import org.las.shared.api.LasException;
import org.springframework.http.HttpStatus;

/** The stored object's checksum no longer matches what was recorded at upload time. */
public class DocumentCorruptedException extends LasException {
  public DocumentCorruptedException(String documentId) {
    super(
        "DOCUMENT_CORRUPTED",
        HttpStatus.CONFLICT,
        "Stored checksum no longer matches for document " + documentId);
  }
}
