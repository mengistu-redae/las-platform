package org.las.cadastre.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.las.access.api.RequiresPermission;
import org.las.cadastre.application.ChildParcelInput;
import org.las.cadastre.application.ParcelDossier;
import org.las.cadastre.application.ParcelService;
import org.las.cadastre.domain.SpatialUnit;
import org.las.shared.api.CurrentUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/parcels")
public class ParcelController {

  private final ParcelService parcelService;
  private final ObjectMapper objectMapper;

  public ParcelController(ParcelService parcelService, ObjectMapper objectMapper) {
    this.parcelService = parcelService;
    this.objectMapper = objectMapper;
  }

  public record ChildParcel(
      @NotBlank String kebeleCode,
      @NotNull JsonNode geometry,
      @NotBlank String accuracyClass,
      String landUse,
      String nationalParcelId,
      UUID surveyorId,
      UUID surveySourceId,
      LocalDate surveyDate) {}

  public record RegisterParcel(
      @NotBlank String kebeleCode,
      @NotNull JsonNode geometry,
      @NotBlank String accuracyClass,
      String landUse,
      String nationalParcelId,
      UUID surveyorId,
      UUID surveySourceId,
      LocalDate surveyDate) {}

  public record SubdivideParcel(@NotEmpty List<ChildParcel> children) {}

  public record ConsolidateParcel(@NotEmpty List<UUID> parentIds, @NotNull ChildParcel child) {}

  @PostMapping
  @RequiresPermission(object = "CADASTRE_SURVEY", action = "CREATE_EDIT")
  public ParcelResponse register(@RequestBody @Valid RegisterParcel body) {
    SpatialUnit unit =
        parcelService.register(
            body.kebeleCode(),
            body.geometry().toString(),
            body.accuracyClass(),
            body.landUse(),
            body.nationalParcelId(),
            body.surveyorId(),
            body.surveySourceId(),
            body.surveyDate(),
            CurrentUser.id());
    return toResponse(unit);
  }

  @PostMapping("/{id}/subdivide")
  @RequiresPermission(object = "CADASTRE_SURVEY", action = "CREATE_EDIT")
  public List<ParcelResponse> subdivide(
      @PathVariable UUID id, @RequestBody @Valid SubdivideParcel body) {
    List<ChildParcelInput> children = body.children().stream().map(this::toInput).toList();
    List<SpatialUnit> created =
        parcelService.subdivide(id, children, UUID.randomUUID(), CurrentUser.id());
    return created.stream().map(this::toResponse).toList();
  }

  @PostMapping("/consolidate")
  @RequiresPermission(object = "CADASTRE_SURVEY", action = "CREATE_EDIT")
  public ParcelResponse consolidate(@RequestBody @Valid ConsolidateParcel body) {
    SpatialUnit merged =
        parcelService.consolidate(
            body.parentIds(), toInput(body.child()), UUID.randomUUID(), CurrentUser.id());
    return toResponse(merged);
  }

  @GetMapping
  @RequiresPermission(object = "CADASTRE_SURVEY", action = "VIEW")
  public List<ParcelResponse> search(
      @RequestParam(required = false) String bbox,
      @RequestParam(required = false) String kebele,
      @RequestParam(required = false) String q) {
    return parcelService.search(parseBbox(bbox), kebele, q, CurrentUser.id()).stream()
        .map(this::toResponse)
        .toList();
  }

  @GetMapping("/{id}")
  @RequiresPermission(object = "CADASTRE_SURVEY", action = "VIEW")
  public ParcelResponse get(@PathVariable UUID id) {
    return toResponse(parcelService.get(id, CurrentUser.id()));
  }

  @GetMapping("/{id}/lineage")
  @RequiresPermission(object = "CADASTRE_SURVEY", action = "VIEW")
  public List<LineageStepResponse> lineage(
      @PathVariable UUID id, @RequestParam(defaultValue = "both") String direction) {
    return parcelService.lineage(id, direction).stream().map(LineageStepResponse::from).toList();
  }

  @GetMapping("/{id}/dossier")
  @RequiresPermission(object = "CADASTRE_SURVEY", action = "VIEW")
  public ParcelDossierResponse dossier(@PathVariable UUID id) {
    ParcelDossier dossier = parcelService.dossier(id, CurrentUser.id());
    return new ParcelDossierResponse(
        toResponse(dossier.current()),
        dossier.previousBoundaries().stream().map(this::toResponse).toList(),
        dossier.lineage().stream().map(LineageStepResponse::from).toList());
  }

  private ChildParcelInput toInput(ChildParcel c) {
    return new ChildParcelInput(
        c.kebeleCode(),
        c.geometry().toString(),
        c.accuracyClass(),
        c.landUse(),
        c.nationalParcelId(),
        c.surveyorId(),
        c.surveySourceId(),
        c.surveyDate());
  }

  private ParcelResponse toResponse(SpatialUnit unit) {
    JsonNode geometry;
    try {
      geometry = objectMapper.readTree(parcelService.toGeoJson(unit.geom()));
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("Could not parse stored geometry as GeoJSON", e);
    }
    return new ParcelResponse(
        unit.id(),
        unit.nationalParcelId(),
        unit.localParcelNo(),
        unit.displayAlias(),
        unit.legacyParcelNos(),
        unit.kebeleCode(),
        geometry,
        unit.areaM2(),
        unit.accuracyClass(),
        unit.surveySourceId(),
        unit.surveyorId(),
        unit.surveyDate(),
        unit.landUse(),
        unit.lifecycleStatus(),
        unit.origin(),
        unit.version());
  }

  private double[] parseBbox(String bbox) {
    if (bbox == null || bbox.isBlank()) {
      return null;
    }
    String[] parts = bbox.split(",");
    if (parts.length != 4) {
      throw new IllegalArgumentException("bbox must be minLon,minLat,maxLon,maxLat");
    }
    return new double[] {
      Double.parseDouble(parts[0]),
      Double.parseDouble(parts[1]),
      Double.parseDouble(parts[2]),
      Double.parseDouble(parts[3])
    };
  }
}
