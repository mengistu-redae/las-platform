package org.las.cadastre.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.las.access.api.ScopeResolver;
import org.las.audit.api.AuditRecorder;
import org.las.cadastre.api.ParcelCreated;
import org.las.cadastre.api.ParcelMerged;
import org.las.cadastre.api.ParcelSplit;
import org.las.cadastre.domain.ParcelLineage;
import org.las.cadastre.domain.SpatialUnit;
import org.las.cadastre.infrastructure.ParcelGeometryQueries;
import org.las.cadastre.infrastructure.ParcelLineageRepository;
import org.las.cadastre.infrastructure.ParcelSequence;
import org.las.cadastre.infrastructure.SpatialUnitRepository;
import org.las.configuration.api.JurisdictionProfile;
import org.las.configuration.api.JurisdictionReader;
import org.las.configuration.api.ScopeContext;
import org.las.configuration.api.SettingsReader;
import org.locationtech.jts.geom.Geometry;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Parcel registration, subdivision and consolidation (Section 5.2, 5.3, 5.5 of
 * docs/system-design.md). Correction and renumbering (also valid {@code parcel_lineage} types) are
 * catalogue services for a later milestone (Section 6.6 / M9) — not built here.
 */
@Service
public class ParcelService {

  private static final String OBJECT = "CADASTRE_SURVEY";
  private static final String CREATE_EDIT = "CREATE_EDIT";
  private static final String VIEW = "VIEW";
  private static final String OVERLAP_TOLERANCE_KEY = "cadastre.parcel.overlap_tolerance_m2";
  private static final String AREA_TOLERANCE_KEY =
      "cadastre.parcel.area_tolerance_m2_by_accuracy_class";

  private final SpatialUnitRepository spatialUnits;
  private final ParcelLineageRepository parcelLineages;
  private final ParcelGeometryQueries geometryQueries;
  private final ParcelSequence parcelSequence;
  private final SettingsReader settingsReader;
  private final JurisdictionReader jurisdictionReader;
  private final ScopeResolver scopeResolver;
  private final AuditRecorder auditRecorder;
  private final ApplicationEventPublisher events;
  private final ObjectMapper objectMapper;

  @PersistenceContext private EntityManager em;

  public ParcelService(
      SpatialUnitRepository spatialUnits,
      ParcelLineageRepository parcelLineages,
      ParcelGeometryQueries geometryQueries,
      ParcelSequence parcelSequence,
      SettingsReader settingsReader,
      JurisdictionReader jurisdictionReader,
      ScopeResolver scopeResolver,
      AuditRecorder auditRecorder,
      ApplicationEventPublisher events,
      ObjectMapper objectMapper) {
    this.spatialUnits = spatialUnits;
    this.parcelLineages = parcelLineages;
    this.geometryQueries = geometryQueries;
    this.parcelSequence = parcelSequence;
    this.settingsReader = settingsReader;
    this.jurisdictionReader = jurisdictionReader;
    this.scopeResolver = scopeResolver;
    this.auditRecorder = auditRecorder;
    this.events = events;
    this.objectMapper = objectMapper;
  }

  @Transactional
  public SpatialUnit register(
      String kebeleCode,
      String geoJson,
      String accuracyClass,
      String landUse,
      String nationalParcelId,
      UUID surveyorId,
      UUID surveySourceId,
      java.time.LocalDate surveyDate,
      String createdBy) {
    validateNationalParcelId(nationalParcelId);
    checkKebeleScope(createdBy, CREATE_EDIT, kebeleCode);

    Geometry geom = geometryQueries.fromGeoJson(geoJson);
    checkNoOverlap(geom, Set.of(), overlapTolerance());

    String localParcelNo = nextLocalParcelNo(kebeleCode);
    SpatialUnit unit =
        new SpatialUnit(
            nationalParcelId,
            localParcelNo,
            kebeleCode,
            geom,
            accuracyClass,
            surveySourceId,
            surveyorId,
            surveyDate,
            landUse,
            "REGISTERED",
            "ADJUDICATION",
            1,
            createdBy);
    unit = saveAndRefresh(unit);

    auditRecorder.record(
        new ParcelAuditEvent(
            createdBy,
            "PARCEL_REGISTERED",
            OBJECT + ":" + CREATE_EDIT,
            "SPATIAL_UNIT",
            unit.id().toString(),
            null,
            toJson(Map.of("localParcelNo", localParcelNo, "kebeleCode", kebeleCode)),
            null,
            null));
    events.publishEvent(new ParcelCreated(unit.id(), localParcelNo, kebeleCode));
    return unit;
  }

  @Transactional
  public List<SpatialUnit> subdivide(
      UUID parentId, List<ChildParcelInput> children, UUID transactionId, String createdBy) {
    if (children == null || children.size() < 2) {
      throw new IllegalArgumentException("Subdivision needs at least two child parcels");
    }
    SpatialUnit parent =
        spatialUnits
            .findByIdAndValidToIsNull(parentId)
            .orElseThrow(() -> new IllegalArgumentException("Unknown parcel"));
    checkKebeleScope(createdBy, CREATE_EDIT, parent.kebeleCode());

    List<Geometry> childGeoms =
        children.stream().map(c -> geometryQueries.fromGeoJson(c.geoJson())).toList();
    double overlapTol = overlapTolerance();
    checkChildrenDoNotOverlapEachOther(childGeoms, overlapTol);
    for (Geometry childGeom : childGeoms) {
      checkNoOverlap(childGeom, Set.of(parentId), overlapTol);
    }

    double childrenArea = childGeoms.stream().mapToDouble(geometryQueries::areaOf).sum();
    double parentArea = parent.areaM2().doubleValue();
    double areaTol =
        areaTolerance(children.stream().map(ChildParcelInput::accuracyClass).distinct().toList());
    if (Math.abs(childrenArea - parentArea) > areaTol) {
      throw new ParcelAreaMismatchException(
          "Children total area %.2f m2 does not match parent area %.2f m2 (tolerance %.2f m2)"
              .formatted(childrenArea, parentArea, areaTol));
    }

    parent.retire();
    spatialUnits.save(parent);

    List<SpatialUnit> created = new ArrayList<>();
    for (int i = 0; i < children.size(); i++) {
      ChildParcelInput input = children.get(i);
      Geometry childGeom = childGeoms.get(i);
      String localParcelNo = nextLocalParcelNo(input.kebeleCode());
      SpatialUnit child =
          new SpatialUnit(
              input.nationalParcelId(),
              localParcelNo,
              input.kebeleCode(),
              childGeom,
              input.accuracyClass(),
              input.surveySourceId(),
              input.surveyorId(),
              input.surveyDate(),
              input.landUse(),
              "REGISTERED",
              "SUBDIVISION",
              1,
              createdBy);
      child.assignDisplayAlias(parent.localParcelNo() + "-" + (char) ('A' + i));
      child = saveAndRefresh(child);
      created.add(child);
      parcelLineages.save(
          new ParcelLineage(
              parentId,
              child.id(),
              "SUBDIVISION",
              transactionId,
              input.surveySourceId(),
              BigDecimal.valueOf(geometryQueries.areaOf(childGeom)),
              createdBy));
    }

    auditRecorder.record(
        new ParcelAuditEvent(
            createdBy,
            "PARCEL_SUBDIVIDED",
            OBJECT + ":" + CREATE_EDIT,
            "SPATIAL_UNIT",
            parentId.toString(),
            toJson(Map.of("localParcelNo", parent.localParcelNo())),
            toJson(Map.of("childIds", created.stream().map(c -> c.id().toString()).toList())),
            null,
            null));
    events.publishEvent(
        new ParcelSplit(parentId, created.stream().map(SpatialUnit::id).toList(), transactionId));
    return created;
  }

  @Transactional
  public SpatialUnit consolidate(
      List<UUID> parentIds, ChildParcelInput childInput, UUID transactionId, String createdBy) {
    if (parentIds == null || parentIds.size() < 2) {
      throw new IllegalArgumentException("Consolidation needs at least two parent parcels");
    }
    List<SpatialUnit> parents =
        parentIds.stream()
            .map(
                id ->
                    spatialUnits
                        .findByIdAndValidToIsNull(id)
                        .orElseThrow(() -> new IllegalArgumentException("Unknown parcel " + id)))
            .toList();
    for (SpatialUnit parent : parents) {
      checkKebeleScope(createdBy, CREATE_EDIT, parent.kebeleCode());
    }

    Geometry childGeom = geometryQueries.fromGeoJson(childInput.geoJson());
    checkNoOverlap(childGeom, Set.copyOf(parentIds), overlapTolerance());

    double childArea = geometryQueries.areaOf(childGeom);
    double parentsArea = parents.stream().mapToDouble(p -> p.areaM2().doubleValue()).sum();
    double areaTol =
        areaTolerance(parents.stream().map(SpatialUnit::accuracyClass).distinct().toList());
    if (Math.abs(childArea - parentsArea) > areaTol) {
      throw new ParcelAreaMismatchException(
          "Child area %.2f m2 does not match parents' total area %.2f m2 (tolerance %.2f m2)"
              .formatted(childArea, parentsArea, areaTol));
    }

    for (SpatialUnit parent : parents) {
      parent.retire();
      spatialUnits.save(parent);
    }

    String localParcelNo = nextLocalParcelNo(childInput.kebeleCode());
    SpatialUnit child =
        new SpatialUnit(
            childInput.nationalParcelId(),
            localParcelNo,
            childInput.kebeleCode(),
            childGeom,
            childInput.accuracyClass(),
            childInput.surveySourceId(),
            childInput.surveyorId(),
            childInput.surveyDate(),
            childInput.landUse(),
            "REGISTERED",
            "CONSOLIDATION",
            1,
            createdBy);
    child = saveAndRefresh(child);

    for (SpatialUnit parent : parents) {
      parcelLineages.save(
          new ParcelLineage(
              parent.id(),
              child.id(),
              "CONSOLIDATION",
              transactionId,
              childInput.surveySourceId(),
              parent.areaM2(),
              createdBy));
    }

    auditRecorder.record(
        new ParcelAuditEvent(
            createdBy,
            "PARCEL_CONSOLIDATED",
            OBJECT + ":" + CREATE_EDIT,
            "SPATIAL_UNIT",
            child.id().toString(),
            toJson(Map.of("parentIds", parentIds.stream().map(UUID::toString).toList())),
            toJson(Map.of("localParcelNo", localParcelNo)),
            null,
            null));
    events.publishEvent(new ParcelMerged(parentIds, child.id(), transactionId));
    return child;
  }

  public List<SpatialUnit> search(double[] bbox, String kebele, String q, String userId) {
    Optional<Set<String>> scope = scopeResolver.kebeleScopeFor(userId, OBJECT, VIEW);
    List<SpatialUnit> candidates;
    if (bbox != null) {
      List<UUID> ids = geometryQueries.idsWithinBbox(bbox[0], bbox[1], bbox[2], bbox[3]);
      candidates = ids.isEmpty() ? List.of() : spatialUnits.findAllById(ids);
    } else if (kebele != null && !kebele.isBlank() && q != null && !q.isBlank()) {
      candidates = spatialUnits.searchByKebeleAndText(kebele, q);
    } else if (kebele != null && !kebele.isBlank()) {
      candidates = spatialUnits.findCurrentByKebele(kebele);
    } else if (q != null && !q.isBlank()) {
      candidates = spatialUnits.searchByText(q);
    } else {
      candidates = spatialUnits.findAllCurrent();
    }

    if (scope.isPresent()) {
      Set<String> allowed = scope.get();
      candidates = candidates.stream().filter(p -> allowed.contains(p.kebeleCode())).toList();
    }
    if (bbox != null) {
      if (kebele != null && !kebele.isBlank()) {
        candidates = candidates.stream().filter(p -> kebele.equals(p.kebeleCode())).toList();
      }
      if (q != null && !q.isBlank()) {
        String needle = q.toLowerCase();
        candidates =
            candidates.stream()
                .filter(
                    p ->
                        containsIgnoreCase(p.localParcelNo(), needle)
                            || containsIgnoreCase(p.nationalParcelId(), needle))
                .toList();
      }
    }
    return candidates;
  }

  public SpatialUnit get(UUID id, String userId) {
    SpatialUnit unit =
        spatialUnits
            .findByIdAndValidToIsNull(id)
            .orElseThrow(() -> new IllegalArgumentException("Unknown parcel"));
    checkKebeleScope(userId, VIEW, unit.kebeleCode());
    return unit;
  }

  public ParcelDossier dossier(UUID id, String userId) {
    SpatialUnit current = get(id, userId);
    Set<UUID> ancestorIds =
        traverse(id, true).stream().map(ParcelLineage::parentId).collect(Collectors.toSet());
    List<SpatialUnit> previousBoundaries =
        ancestorIds.isEmpty() ? List.of() : spatialUnits.findAllById(ancestorIds);
    return new ParcelDossier(current, previousBoundaries, lineage(id, "both"));
  }

  public List<ParcelLineage> lineage(UUID id, String direction) {
    return switch (direction) {
      case "ancestors" -> traverse(id, true);
      case "descendants" -> traverse(id, false);
      case "both" -> {
        List<ParcelLineage> combined = new ArrayList<>(traverse(id, true));
        combined.addAll(traverse(id, false));
        yield combined;
      }
      default -> throw new IllegalArgumentException("Unknown lineage direction: " + direction);
    };
  }

  public String toGeoJson(Geometry geom) {
    return geometryQueries.toGeoJson(geom);
  }

  private List<ParcelLineage> traverse(UUID start, boolean upward) {
    List<ParcelLineage> acc = new ArrayList<>();
    Set<UUID> seen = new HashSet<>();
    Deque<UUID> queue = new ArrayDeque<>(List.of(start));
    while (!queue.isEmpty()) {
      UUID node = queue.poll();
      if (!seen.add(node)) {
        continue;
      }
      List<ParcelLineage> edges =
          upward ? parcelLineages.findByChildId(node) : parcelLineages.findByParentId(node);
      for (ParcelLineage edge : edges) {
        acc.add(edge);
        queue.add(upward ? edge.parentId() : edge.childId());
      }
    }
    return acc;
  }

  private void checkKebeleScope(String userId, String action, String kebeleCode) {
    Optional<Set<String>> scope = scopeResolver.kebeleScopeFor(userId, OBJECT, action);
    if (scope.isPresent() && !scope.get().contains(kebeleCode)) {
      throw new ParcelOutOfScopeException(kebeleCode);
    }
  }

  private void checkNoOverlap(Geometry candidate, Set<UUID> excludeIds, double tolerance) {
    for (Object[] row : geometryQueries.overlapsOf(candidate)) {
      UUID id = (UUID) row[0];
      if (excludeIds.contains(id)) {
        continue;
      }
      double area = ((Number) row[1]).doubleValue();
      if (area > tolerance) {
        throw new ParcelOverlapException("Overlaps parcel %s by %.2f m2".formatted(id, area));
      }
    }
  }

  private void checkChildrenDoNotOverlapEachOther(List<Geometry> childGeoms, double tolerance) {
    for (int i = 0; i < childGeoms.size(); i++) {
      for (int j = i + 1; j < childGeoms.size(); j++) {
        BigDecimal overlap = geometryQueries.overlapArea(childGeoms.get(i), childGeoms.get(j));
        if (overlap.doubleValue() > tolerance) {
          throw new ParcelOverlapException(
              "Children %d and %d overlap by %.2f m2".formatted(i, j, overlap.doubleValue()));
        }
      }
    }
  }

  /**
   * {@code area_m2} is {@code GENERATED ALWAYS AS (ST_Area(geom)) STORED} — Postgres computes it on
   * insert, but the in-memory entity stays stale until re-read. Flush forces the insert to run now
   * (inside this transaction), then refresh reads the row back with the computed value.
   *
   * <p>{@code save()} returns the managed instance, not necessarily the one passed in: these
   * entities assign their own id, so Spring Data can't tell "new" from "existing" and calls {@code
   * merge()}, which never attaches the original reference. Callers must use the return value, not
   * the argument.
   */
  private SpatialUnit saveAndRefresh(SpatialUnit unit) {
    SpatialUnit managed = spatialUnits.save(unit);
    em.flush();
    em.refresh(managed);
    return managed;
  }

  private String nextLocalParcelNo(String kebeleCode) {
    long seq = parcelSequence.next(kebeleCode);
    String jurisdictionCode =
        jurisdictionReader
            .current()
            .map(JurisdictionProfile::code)
            .orElseThrow(() -> new IllegalStateException("No jurisdiction profile configured"));
    return ParcelNumberFormat.format(jurisdictionCode, kebeleCode, seq);
  }

  private void validateNationalParcelId(String nationalParcelId) {
    if (nationalParcelId == null || nationalParcelId.isBlank()) {
      return;
    }
    if (!nationalParcelId.matches("[A-Za-z0-9-]{1,40}")) {
      throw new IllegalArgumentException(
          "national parcel id must be 1-40 alphanumeric/hyphen characters");
    }
  }

  private double overlapTolerance() {
    return settingsReader
        .get(OVERLAP_TOLERANCE_KEY, ScopeContext.global())
        .map(Double::parseDouble)
        .orElseThrow(
            () -> new IllegalStateException("Missing required setting: " + OVERLAP_TOLERANCE_KEY));
  }

  /**
   * The most permissive (largest) tolerance among the given accuracy classes: the overall
   * measurement's precision can be no better than its least precise input.
   */
  private double areaTolerance(List<String> accuracyClasses) {
    String json =
        settingsReader
            .get(AREA_TOLERANCE_KEY, ScopeContext.global())
            .orElseThrow(
                () -> new IllegalStateException("Missing required setting: " + AREA_TOLERANCE_KEY));
    Map<String, Double> byClass;
    try {
      byClass = objectMapper.readValue(json, new TypeReference<Map<String, Double>>() {});
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("Malformed setting value for " + AREA_TOLERANCE_KEY, e);
    }
    return accuracyClasses.stream()
        .map(byClass::get)
        .filter(Objects::nonNull)
        .max(Double::compare)
        .orElseThrow(
            () -> new IllegalStateException("No area tolerance configured for " + accuracyClasses));
  }

  private boolean containsIgnoreCase(String haystack, String needleLowerCase) {
    return haystack != null && haystack.toLowerCase().contains(needleLowerCase);
  }

  private String toJson(Object value) {
    try {
      return objectMapper.writeValueAsString(value);
    } catch (JsonProcessingException e) {
      return null;
    }
  }
}
