package org.las.references.application;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * QR images for printable labels (Section 9.4: "Generated on demand as SVG or PNG (ZXing)"). The QR
 * holds only {@code {jurisdiction.publicBaseUrl}/q/{token}} — no personal data.
 */
@Service
public class QrCodeService {

  private static final int SIZE_PX = 300;

  private final String publicBaseUrl;

  public QrCodeService(@Value("${las.references.public-base-url:}") String publicBaseUrl) {
    this.publicBaseUrl = publicBaseUrl;
  }

  public String urlFor(String qrToken) {
    return publicBaseUrl + "/q/" + qrToken;
  }

  public byte[] png(String qrToken) {
    try {
      BitMatrix matrix =
          new QRCodeWriter().encode(urlFor(qrToken), BarcodeFormat.QR_CODE, SIZE_PX, SIZE_PX);
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      MatrixToImageWriter.writeToStream(matrix, "PNG", out);
      return out.toByteArray();
    } catch (WriterException | IOException e) {
      throw new IllegalStateException("Could not generate QR code", e);
    }
  }
}
