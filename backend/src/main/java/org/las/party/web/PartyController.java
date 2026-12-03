package org.las.party.web;

import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.UUID;
import org.las.access.api.RequiresPermission;
import org.las.party.application.PartyService;
import org.las.shared.api.CurrentUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/parties")
public class PartyController {

  private final PartyService partyService;

  public PartyController(PartyService partyService) {
    this.partyService = partyService;
  }

  public record CreateParty(
      @NotBlank String partyType,
      @NotBlank String name,
      String idNumber,
      String phone,
      String email,
      String address) {}

  public record UpdateParty(
      @NotBlank String name, String idNumber, String phone, String email, String address) {}

  @PostMapping
  @RequiresPermission(object = "FRONT_OFFICE", action = "CREATE_EDIT")
  public PartyResponse create(@RequestBody CreateParty body) {
    return PartyResponse.from(
        partyService.create(
            body.partyType(),
            body.name(),
            body.idNumber(),
            body.phone(),
            body.email(),
            body.address(),
            CurrentUser.id()));
  }

  @PutMapping("/{id}")
  @RequiresPermission(object = "FRONT_OFFICE", action = "CREATE_EDIT")
  public PartyResponse update(@PathVariable UUID id, @RequestBody UpdateParty body) {
    return PartyResponse.from(
        partyService.update(
            id,
            body.name(),
            body.idNumber(),
            body.phone(),
            body.email(),
            body.address(),
            CurrentUser.id()));
  }

  @GetMapping
  public List<PartyResponse> search(@RequestParam("q") String query) {
    return partyService.search(query).stream().map(PartyResponse::from).toList();
  }

  @GetMapping("/{id}")
  public PartyResponse get(@PathVariable UUID id) {
    return PartyResponse.from(partyService.get(id));
  }
}
