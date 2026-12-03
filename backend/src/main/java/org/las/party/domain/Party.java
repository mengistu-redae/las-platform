package org.las.party.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * LA_Party (Section 5.1 of docs/system-design.md). A legal record: versioned, never updated or
 * deleted in place (Section 5.3) — updates go through {@link org.las.shared.api.VersioningHelper}.
 */
@Entity
@Table(name = "party", schema = "party")
public class Party {

  @Id private UUID id;

  @Column(name = "party_type", nullable = false)
  private String partyType;

  @Column(nullable = false)
  private String name;

  @Column(name = "id_number")
  private String idNumber;

  private String phone;

  private String email;

  private String address;

  @Column(name = "valid_from", nullable = false)
  private Instant validFrom;

  @Column(name = "valid_to")
  private Instant validTo;

  @Column(nullable = false)
  private int version;

  @Column(name = "created_by", nullable = false)
  private String createdBy;

  protected Party() {}

  public Party(
      String partyType,
      String name,
      String idNumber,
      String phone,
      String email,
      String address,
      String createdBy) {
    this(UUID.randomUUID(), partyType, name, idNumber, phone, email, address, createdBy, 1);
  }

  private Party(
      UUID id,
      String partyType,
      String name,
      String idNumber,
      String phone,
      String email,
      String address,
      String createdBy,
      int version) {
    this.id = id;
    this.partyType = partyType;
    this.name = name;
    this.idNumber = idNumber;
    this.phone = phone;
    this.email = email;
    this.address = address;
    this.createdBy = createdBy;
    this.version = version;
    this.validFrom = Instant.now();
  }

  /** Builds the next version of this party (new id, incremented version), per Section 5.3. */
  public Party nextVersion(
      String name, String idNumber, String phone, String email, String address) {
    return new Party(
        UUID.randomUUID(),
        this.partyType,
        name,
        idNumber,
        phone,
        email,
        address,
        this.createdBy,
        this.version + 1);
  }

  public void close() {
    this.validTo = Instant.now();
  }

  public UUID id() {
    return id;
  }

  public String partyType() {
    return partyType;
  }

  public String name() {
    return name;
  }

  public String idNumber() {
    return idNumber;
  }

  public String phone() {
    return phone;
  }

  public String email() {
    return email;
  }

  public String address() {
    return address;
  }

  public int version() {
    return version;
  }

  public Instant validTo() {
    return validTo;
  }
}
