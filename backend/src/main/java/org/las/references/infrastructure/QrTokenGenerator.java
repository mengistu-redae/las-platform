package org.las.references.infrastructure;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * An opaque QR token: random bytes plus a truncated HMAC-SHA256, so it can't be guessed or forged
 * (Section 9.4: "The token is the reference ID plus a truncated HMAC-SHA256 ... cannot be guessed
 * or forged. No personal data is ever encoded in a QR code.").
 */
@Component
public class QrTokenGenerator {

  private static final SecureRandom RANDOM = new SecureRandom();

  private final byte[] signingKey;

  public QrTokenGenerator(@Value("${las.references.qr-signing-key}") String signingKey) {
    this.signingKey = signingKey.getBytes(StandardCharsets.UTF_8);
  }

  public String generate() {
    byte[] randomPart = new byte[16];
    RANDOM.nextBytes(randomPart);
    String randomHex = java.util.HexFormat.of().formatHex(randomPart);
    String signature = hmac(randomHex).substring(0, 16);
    return randomHex + signature;
  }

  private String hmac(String value) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(signingKey, "HmacSHA256"));
      byte[] result = mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
      return java.util.HexFormat.of().formatHex(result);
    } catch (Exception e) {
      throw new IllegalStateException("Could not compute HMAC", e);
    }
  }
}
