package org.las.documents.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.las.audit.api.AuditRecorder;
import org.las.documents.domain.Document;
import org.las.documents.infrastructure.DocumentRepository;
import org.las.documents.infrastructure.DocumentStorageClient;
import org.las.references.api.IssuedReference;
import org.las.references.api.ReferenceIssuer;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

/**
 * Covers M3's AC: "uploaded file retrievable; SHA-256 stored" — against a real SeaweedFS container
 * (ADR 0002's production S3 provider), not a mock, since the whole point is proving the storage
 * round-trip actually works.
 */
class DocumentServiceTest {

  private static final int S3_PORT = 8333;

  private static GenericContainer<?> seaweed;
  private static DocumentStorageClient storageClient;

  @BeforeAll
  static void startSeaweedFs() {
    seaweed =
        new GenericContainer<>("chrislusf/seaweedfs:latest")
            .withExposedPorts(S3_PORT)
            .withCommand("server", "-dir=/data", "-s3", "-s3.port=" + S3_PORT, "-ip.bind=0.0.0.0")
            .waitingFor(Wait.forListeningPort());
    seaweed.start();

    S3Client s3 =
        S3Client.builder()
            .endpointOverride(
                URI.create("http://" + seaweed.getHost() + ":" + seaweed.getMappedPort(S3_PORT)))
            .region(Region.US_EAST_1)
            .credentialsProvider(
                StaticCredentialsProvider.create(AwsBasicCredentials.create("test", "test")))
            .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
            .build();
    storageClient = new DocumentStorageClient(s3, "las-documents-test");
    storageClient.ensureBucketExists();
  }

  @AfterAll
  static void stopSeaweedFs() {
    if (seaweed != null) {
      seaweed.stop();
    }
  }

  @Test
  void uploadedFileIsRetrievableWithMatchingChecksum() {
    DocumentRepository documents = mock(DocumentRepository.class);
    ReferenceIssuer referenceIssuer = mock(ReferenceIssuer.class);
    AuditRecorder auditRecorder = mock(AuditRecorder.class);
    when(referenceIssuer.issue(any(), any(), any(), any()))
        .thenReturn(new IssuedReference(UUID.randomUUID(), "DOC-2026-000001-50", "token123"));
    when(documents.save(any())).thenAnswer(inv -> inv.getArgument(0));

    DocumentService service =
        new DocumentService(
            documents, storageClient, referenceIssuer, auditRecorder, new ObjectMapper());

    byte[] content = "a scanned title deed, in bytes".getBytes(StandardCharsets.UTF_8);
    Document uploaded = service.upload(content, "deed.pdf", "application/pdf", "fo-user-1");

    assertThat(uploaded.sha256Checksum()).isEqualTo(sha256Hex(content));
    assertThat(uploaded.sizeBytes()).isEqualTo(content.length);

    when(documents.findById(uploaded.id())).thenReturn(java.util.Optional.of(uploaded));
    DocumentService.DownloadedDocument downloaded = service.download(uploaded.id());

    assertThat(downloaded.content()).isEqualTo(content);
    assertThat(downloaded.filename()).isEqualTo("deed.pdf");
  }

  private static String sha256Hex(byte[] content) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }
}
