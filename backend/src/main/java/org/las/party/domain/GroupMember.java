package org.las.party.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** LA_GroupParty: spouses, heirs, associations, with a share per member (Section 5.1). */
@Entity
@Table(name = "group_member", schema = "party")
public class GroupMember {

  @Id private UUID id;

  @Column(name = "group_party_id", nullable = false)
  private UUID groupPartyId;

  @Column(name = "member_party_id", nullable = false)
  private UUID memberPartyId;

  @Column(name = "relationship_type", nullable = false)
  private String relationshipType;

  @Column(name = "share_num")
  private Integer shareNum;

  @Column(name = "share_den")
  private Integer shareDen;

  @Column(name = "valid_from", nullable = false)
  private Instant validFrom;

  @Column(name = "valid_to")
  private Instant validTo;

  protected GroupMember() {}

  public GroupMember(
      UUID groupPartyId,
      UUID memberPartyId,
      String relationshipType,
      Integer shareNum,
      Integer shareDen) {
    this.id = UUID.randomUUID();
    this.groupPartyId = groupPartyId;
    this.memberPartyId = memberPartyId;
    this.relationshipType = relationshipType;
    this.shareNum = shareNum;
    this.shareDen = shareDen;
    this.validFrom = Instant.now();
  }

  public UUID id() {
    return id;
  }

  public UUID groupPartyId() {
    return groupPartyId;
  }

  public UUID memberPartyId() {
    return memberPartyId;
  }
}
