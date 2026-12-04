package org.las.registry.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.las.access.api.RequiresPermission;
import org.las.registry.application.HolderInput;
import org.las.registry.application.RegistryService;
import org.las.registry.domain.RrrParty;
import org.las.shared.api.CurrentUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class RegistryController {

  private final RegistryService registryService;

  public RegistryController(RegistryService registryService) {
    this.registryService = registryService;
  }

  public record HolderRequest(
      @NotNull UUID partyId, @NotBlank String role, int shareNum, int shareDen) {
    HolderInput toInput() {
      return new HolderInput(partyId, role, shareNum, shareDen);
    }
  }

  public record CreateHolding(
      @NotEmpty List<UUID> spatialUnitIds, @NotEmpty List<String> relationshipTypes) {}

  public record RegisterRight(
      @NotBlank String rrrClass,
      @NotBlank String rrrType,
      @NotEmpty List<HolderRequest> holders,
      @NotNull UUID sourceId,
      LocalDate leaseStart,
      LocalDate leaseEnd,
      BigDecimal leasePriceEtb,
      String jointSpousalOptOutReason) {}

  public record UpdateHoldersRequest(
      @NotEmpty List<HolderRequest> holders, @NotNull UUID sourceId, String reason) {}

  @PostMapping("/holdings")
  @RequiresPermission(object = "REGISTRY", action = "CREATE_EDIT")
  public BaUnitResponse createHolding(@RequestBody @Valid CreateHolding body) {
    return BaUnitResponse.from(
        registryService.createHolding(
            body.spatialUnitIds(), body.relationshipTypes(), CurrentUser.id()));
  }

  @PostMapping("/holdings/{id}/rrrs")
  @RequiresPermission(object = "REGISTRY", action = "CREATE_EDIT")
  public RrrResponse registerRight(@PathVariable UUID id, @RequestBody @Valid RegisterRight body) {
    return RrrResponse.from(
        registryService.registerRight(
            id,
            body.rrrClass(),
            body.rrrType(),
            body.holders().stream().map(HolderRequest::toInput).toList(),
            body.sourceId(),
            body.leaseStart(),
            body.leaseEnd(),
            body.leasePriceEtb(),
            body.jointSpousalOptOutReason(),
            CurrentUser.id()));
  }

  @PostMapping("/rrrs/{id}/holders")
  @RequiresPermission(object = "REGISTRY", action = "CREATE_EDIT")
  public List<RrrPartyResponse> updateHolders(
      @PathVariable UUID id, @RequestBody @Valid UpdateHoldersRequest body) {
    List<RrrParty> updated =
        registryService.updateHolders(
            id,
            body.holders().stream().map(HolderRequest::toInput).toList(),
            body.sourceId(),
            body.reason(),
            CurrentUser.id());
    return updated.stream().map(RrrPartyResponse::from).toList();
  }

  @GetMapping("/holdings/{id}")
  @RequiresPermission(object = "REGISTRY", action = "VIEW")
  public HoldingDetailResponse holding(@PathVariable UUID id) {
    return HoldingDetailResponse.from(registryService.holdingDetail(id));
  }

  @GetMapping("/holdings/{id}/history")
  @RequiresPermission(object = "REGISTRY", action = "VIEW")
  public RegistryHistoryResponse history(@PathVariable UUID id) {
    return RegistryHistoryResponse.from(registryService.history(id));
  }

  @GetMapping("/parcels/{parcelId}/holdings")
  @RequiresPermission(object = "REGISTRY", action = "VIEW")
  public List<BaUnitResponse> holdingsForParcel(@PathVariable UUID parcelId) {
    return registryService.holdingsForParcel(parcelId).stream().map(BaUnitResponse::from).toList();
  }
}
