package org.las.documents.infrastructure;

import jakarta.annotation.PostConstruct;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.BucketAlreadyOwnedByYouException;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

/** Thin wrapper over the S3 client for the {@code las-documents} bucket (ADR 0002: SeaweedFS). */
@Component
public class DocumentStorageClient {

  private static final Logger log = LoggerFactory.getLogger(DocumentStorageClient.class);

  private final S3Client s3;
  private final String bucket;

  public DocumentStorageClient(S3Client s3, @Value("${las.documents.bucket}") String bucket) {
    this.s3 = s3;
    this.bucket = bucket;
  }

  @PostConstruct
  public void ensureBucketExists() {
    try {
      s3.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
    } catch (BucketAlreadyOwnedByYouException e) {
      // already provisioned — fine
    } catch (RuntimeException e) {
      log.warn("Could not ensure bucket {} exists: {}", bucket, e.getMessage());
    }
  }

  public record StoredObject(String bucket, String key, String sha256Checksum, long sizeBytes) {}

  public StoredObject store(byte[] content, String contentType) {
    String key = UUID.randomUUID().toString();
    s3.putObject(
        PutObjectRequest.builder().bucket(bucket).key(key).contentType(contentType).build(),
        RequestBody.fromBytes(content));
    return new StoredObject(bucket, key, sha256(content), content.length);
  }

  public byte[] retrieve(String bucket, String key) {
    ResponseInputStream<GetObjectResponse> response =
        s3.getObject(GetObjectRequest.builder().bucket(bucket).key(key).build());
    try (response) {
      return response.readAllBytes();
    } catch (java.io.IOException e) {
      throw new IllegalStateException("Could not read document from storage", e);
    }
  }

  public static String sha256(byte[] content) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      return HexFormat.of().formatHex(digest.digest(content));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 not available", e);
    }
  }
}
