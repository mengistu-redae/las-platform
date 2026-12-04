package org.las.registry.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.las.audit.api.AuditRecorder;
import org.las.configuration.api.JurisdictionProfile;
import org.las.configuration.api.JurisdictionReader;
import org.las.party.api.PartyRelationships;
import org.las.registry.domain.BaUnit;
import org.las.registry.domain.BaUnitSpatialUnit;
import org.las.registry.domain.Rrr;
import org.las.registry.domain.RrrParty;
import org.las.registry.infrastructure.BaUnitRepository;
import org.las.registry.infrastructure.BaUnitSpatialUnitRepository;
import org.las.registry.infrastructure.HoldingSequence;
import org.las.registry.infrastructure.RrrPartyRepository;
import org.las.registry.infrastructure.RrrRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Holdings, rights/restrictions/responsibilities and holder shares (Section 5.1, 5.2, 5.3 of
 * docs/system-design.md). No maker-checker/approval workflow here — Annex B's {@code
 * REG_FirstReg_Approver} and the rest of the approval chain belong to M6's approval engine, same
 * scope boundary M4 drew for cadastre. Kebele-scope re-checking (Section 8.1) is also not applied
 * here yet: a holding's kebele is derived from its linked parcel(s), which would mean either
 * coupling this module to {@code cadastre} or trusting a caller-supplied kebele code — left for
 * when a milestone actually needs it, since it isn't one of M5's acceptance criteria.
 */
@Service
public class RegistryService {

  private static final String RIGHT = "RIGHT";

  private final BaUnitRepository baUnits;
  private final BaUnitSpatialUnitRepository links;
  private final RrrRepository rrrs;
  private final RrrPartyRepository rrrParties;
  private final HoldingSequence holdingSequence;
  private final JurisdictionReader jurisdictionReader;
  private final PartyRelationships partyRelationships;
  private final AuditRecorder auditRecorder;
  private final ObjectMapper objectMapper;

  @PersistenceContext private EntityManager em;

  public RegistryService(
      BaUnitRepository baUnits,
      BaUnitSpatialUnitRepository links,
      RrrRepository rrrs,
      RrrPartyRepository rrrParties,
      HoldingSequence holdingSequence,
      JurisdictionReader jurisdictionReader,
      PartyRelationships partyRelationships,
      AuditRecorder auditRecorder,
      ObjectMapper objectMapper) {
    this.baUnits = baUnits;
    this.links = links;
    this.rrrs = rrrs;
    this.rrrParties = rrrParties;
    this.holdingSequence = holdingSequence;
    this.jurisdictionReader = jurisdictionReader;
    this.partyRelationships = partyRelationships;
    this.auditRecorder = auditRecorder;
    this.objectMapper = objectMapper;
  }

  @Transactional
  public BaUnit createHolding(
      List<UUID> spatialUnitIds, List<String> relationshipTypes, String createdBy) {
    if (spatialUnitIds == null || spatialUnitIds.isEmpty()) {
      throw new IllegalArgumentException("A holding needs at least one parcel");
    }
    if (relationshipTypes == null || relationshipTypes.size() != spatialUnitIds.size()) {
      throw new IllegalArgumentException("relationshipTypes must match spatialUnitIds one-to-one");
    }

    String holdingNo = nextHoldingNo();
    BaUnit baUnit = new BaUnit(holdingNo, "ACTIVE");
    baUnits.save(baUnit);

    UUID transactionId = UUID.randomUUID();
    for (int i = 0; i < spatialUnitIds.size(); i++) {
      links.save(
          new BaUnitSpatialUnit(
              baUnit.id(), spatialUnitIds.get(i), relationshipTypes.get(i), transactionId));
    }

    auditRecorder.record(
        new RegistryAuditEvent(
            createdBy,
            "HOLDING_CREATED",
            "REGISTRY:CREATE_EDIT",
            "BA_UNIT",
            baUnit.id().toString(),
            null,
            toJson(Map.of("holdingNo", holdingNo, "parcelCount", spatialUnitIds.size())),
            null,
            null));
    return baUnit;
  }

  @Transactional
  public Rrr registerRight(
      UUID baUnitId,
      String rrrClass,
      String rrrType,
      List<HolderInput> holders,
      UUID sourceId,
      LocalDate leaseStart,
      LocalDate leaseEnd,
      BigDecimal leasePriceEtb,
      String jointSpousalOptOutReason,
      String createdBy) {
    baUnits.findById(baUnitId).orElseThrow(() -> new IllegalArgumentException("Unknown holding"));
    if (holders == null || holders.isEmpty()) {
      throw new IllegalArgumentException("A right needs at least one holder");
    }

    List<HolderInput> effectiveHolders =
        applyJointSpousalDefault(rrrClass, holders, jointSpousalOptOutReason);
    checkSharesSumToOne(effectiveHolders);

    UUID transactionId = UUID.randomUUID();
    Rrr rrr =
        new Rrr(
            baUnitId,
            rrrClass,
            rrrType,
            leaseStart,
            leaseEnd,
            leasePriceEtb,
            sourceId,
            transactionId);
    rrrs.save(rrr);

    Instant now = Instant.now();
    List<RrrParty> created = new ArrayList<>();
    for (HolderInput holder : effectiveHolders) {
      RrrParty party =
          new RrrParty(
              rrr.id(),
              holder.partyId(),
              holder.role(),
              holder.shareNum(),
              holder.shareDen(),
              sourceId,
              transactionId,
              now);
      rrrParties.save(party);
      created.add(party);
    }

    auditRecorder.record(
        new RegistryAuditEvent(
            createdBy,
            "RIGHT_REGISTERED",
            "REGISTRY:CREATE_EDIT",
            "RRR",
            rrr.id().toString(),
            null,
            toJson(holderSnapshot(created)),
            jointSpousalOptOutReason,
            null));
    return rrr;
  }

  @Transactional
  public List<RrrParty> updateHolders(
      UUID rrrId, List<HolderInput> newHolders, UUID sourceId, String reason, String updatedBy) {
    rrrs.findByIdAndValidToIsNull(rrrId)
        .orElseThrow(() -> new IllegalArgumentException("Unknown right"));
    if (newHolders == null || newHolders.isEmpty()) {
      throw new IllegalArgumentException("A right needs at least one holder");
    }
    checkSharesSumToOne(newHolders);

    List<RrrParty> outgoing = rrrParties.findByRrrIdAndValidToIsNull(rrrId);
    Instant now = Instant.now();
    for (RrrParty party : outgoing) {
      party.close(now);
      rrrParties.save(party);
    }
    // Hibernate's action queue runs inserts before updates regardless of call order within a
    // flush, which would insert the new (open-ended) rows before the outgoing ones are closed —
    // tripping the EXCLUDE constraint on two open-ended ranges for the same holder. Flushing here
    // forces the closing UPDATEs to run first.
    em.flush();

    UUID transactionId = UUID.randomUUID();
    List<RrrParty> created = new ArrayList<>();
    for (HolderInput holder : newHolders) {
      RrrParty party =
          new RrrParty(
              rrrId,
              holder.partyId(),
              holder.role(),
              holder.shareNum(),
              holder.shareDen(),
              sourceId,
              transactionId,
              now);
      rrrParties.save(party);
      created.add(party);
    }

    auditRecorder.record(
        new RegistryAuditEvent(
            updatedBy,
            "RIGHT_HOLDERS_UPDATED",
            "REGISTRY:CREATE_EDIT",
            "RRR",
            rrrId.toString(),
            toJson(holderSnapshot(outgoing)),
            toJson(holderSnapshot(created)),
            reason,
            null));
    return created;
  }

  public BaUnit holding(UUID id) {
    return baUnits.findById(id).orElseThrow(() -> new IllegalArgumentException("Unknown holding"));
  }

  public HoldingDetail holdingDetail(UUID baUnitId) {
    BaUnit baUnit = holding(baUnitId);
    List<UUID> spatialUnitIds =
        links.findCurrentByBaUnitId(baUnitId).stream()
            .map(BaUnitSpatialUnit::spatialUnitId)
            .toList();
    List<RrrDetail> rights =
        rrrs.findByBaUnitIdAndValidToIsNull(baUnitId).stream()
            .map(r -> new RrrDetail(r, rrrParties.findByRrrIdAndValidToIsNull(r.id())))
            .toList();
    return new HoldingDetail(baUnit, spatialUnitIds, rights);
  }

  public List<BaUnit> holdingsForParcel(UUID spatialUnitId) {
    return links.findCurrentBySpatialUnitId(spatialUnitId).stream()
        .map(l -> holding(l.baUnitId()))
        .toList();
  }

  public RegistryHistory history(UUID baUnitId) {
    List<Rrr> allRrrs = rrrs.findByBaUnitId(baUnitId);
    List<RrrParty> allParties =
        allRrrs.stream().flatMap(r -> rrrParties.findByRrrId(r.id()).stream()).toList();
    return new RegistryHistory(allRrrs, allParties);
  }

  /**
   * Section 5.3: "Married applicants are registered as co-holders by default." Only applies when
   * registering a RIGHT for exactly one holder who has a recorded spouse (Section 5.1's
   * LA_GroupParty, via {@link PartyRelationships}) — a request that already lists multiple holders
   * is left as given, since it may already be an intentional joint or inherited registration.
   */
  private List<HolderInput> applyJointSpousalDefault(
      String rrrClass, List<HolderInput> holders, String optOutReason) {
    boolean optedOut = optOutReason != null && !optOutReason.isBlank();
    if (!RIGHT.equals(rrrClass) || holders.size() != 1 || optedOut) {
      return holders;
    }
    HolderInput sole = holders.get(0);
    List<UUID> spouses = partyRelationships.spousesOf(sole.partyId());
    if (spouses.isEmpty()) {
      return holders;
    }
    return List.of(
        new HolderInput(sole.partyId(), sole.role(), 1, 2),
        new HolderInput(spouses.get(0), "CO_HOLDER", 1, 2));
  }

  /** Exact fraction arithmetic (no floating/decimal rounding) — Section 5.3's share-sum rule. */
  private void checkSharesSumToOne(List<HolderInput> holders) {
    long denominatorProduct =
        holders.stream().mapToLong(h -> (long) h.shareDen()).reduce(1L, (a, b) -> a * b);
    long numeratorSum =
        holders.stream()
            .mapToLong(h -> (long) h.shareNum() * (denominatorProduct / h.shareDen()))
            .sum();
    if (numeratorSum != denominatorProduct) {
      throw new ShareSumException(
          "Holder shares must sum to exactly 1 (got %d/%d)"
              .formatted(numeratorSum, denominatorProduct));
    }
  }

  private String nextHoldingNo() {
    long seq = holdingSequence.next();
    String jurisdictionCode =
        jurisdictionReader
            .current()
            .map(JurisdictionProfile::code)
            .orElseThrow(() -> new IllegalStateException("No jurisdiction profile configured"));
    return "%s-H%06d".formatted(jurisdictionCode, seq);
  }

  private List<Map<String, Object>> holderSnapshot(List<RrrParty> parties) {
    return parties.stream()
        .map(
            p ->
                Map.<String, Object>of(
                    "partyId", p.partyId().toString(),
                    "role", p.role(),
                    "shareNum", p.shareNum(),
                    "shareDen", p.shareDen()))
        .toList();
  }

  private String toJson(Object value) {
    try {
      return objectMapper.writeValueAsString(value);
    } catch (JsonProcessingException e) {
      return null;
    }
  }
}
