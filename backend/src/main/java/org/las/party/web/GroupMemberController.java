package org.las.party.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import org.las.access.api.RequiresPermission;
import org.las.party.application.PartyService;
import org.las.party.domain.GroupMember;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/parties/{groupId}/members")
public class GroupMemberController {

  private final PartyService partyService;

  public GroupMemberController(PartyService partyService) {
    this.partyService = partyService;
  }

  public record AddMember(
      @NotNull UUID memberPartyId,
      @NotBlank String relationshipType,
      Integer shareNum,
      Integer shareDen) {}

  public record MemberResponse(UUID id, UUID memberPartyId) {
    static MemberResponse from(GroupMember m) {
      return new MemberResponse(m.id(), m.memberPartyId());
    }
  }

  @PostMapping
  @RequiresPermission(object = "FRONT_OFFICE", action = "CREATE_EDIT")
  public MemberResponse add(@PathVariable UUID groupId, @RequestBody AddMember body) {
    return MemberResponse.from(
        partyService.addMember(
            groupId,
            body.memberPartyId(),
            body.relationshipType(),
            body.shareNum(),
            body.shareDen()));
  }
}
