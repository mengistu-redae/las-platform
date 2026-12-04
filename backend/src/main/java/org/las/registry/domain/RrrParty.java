package org.las.registry.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Holder &lt;-&gt; right link (Section 5.2 of docs/system-design.md): time-versioned, so every past
 * holder and share stays traceable. A share change closes this row (sets {@code valid_to}) and
 * inserts a new one — it is never updated in place (Section 5.3).
 */
@Entity
@Table(name = "rrr_party", schema = "registry")
public class RrrParty {

  @Id private UUID id;

  @Column(name = "rrr_id", nullable = false)
  private UUID rrrId;

  @Column(name = "party_id", nullable = false)
  private UUID partyId;

  @Column(nullable = false)
  private String role;

  @Column(name = "share_num")
  private Integer shareNum;

  @Column(name = "share_den")
  private Integer shareDen;

  @Column(name = "source_id", nullable = false)
  private UUID sourceId;

  @Column(name = "transaction_id", nullable = false)
  private UUID transactionId;

  @Column(nullable = false)
  private int version;

  @Column(name = "valid_from", nullable = false)
  private Instant validFrom;

  @Column(name = "valid_to")
  private Instant validTo;

  protected RrrParty() {}

  public RrrParty(
      UUID rrrId,
      UUID partyId,
      String role,
      Integer shareNum,
      Integer shareDen,
      UUID sourceId,
      UUID transactionId,
      Instant validFrom) {
    this.id = UUID.randomUUID();
    this.rrrId = rrrId;
    this.partyId = partyId;
    this.role = role;
    this.shareNum = shareNum;
    this.shareDen = shareDen;
    this.sourceId = sourceId;
    this.transactionId = transactionId;
    this.version = 1;
    this.validFrom = validFrom;
  }

  public void close(Instant at) {
    this.validTo = at;
  }

  public UUID id() {
    return id;
  }

  public UUID rrrId() {
    return rrrId;
  }

  public UUID partyId() {
    return partyId;
  }

  public String role() {
    return role;
  }

  public Integer shareNum() {
    return shareNum;
  }

  public Integer shareDen() {
    return shareDen;
  }

  public Instant validFrom() {
    return validFrom;
  }

  public Instant validTo() {
    return validTo;
  }
}
