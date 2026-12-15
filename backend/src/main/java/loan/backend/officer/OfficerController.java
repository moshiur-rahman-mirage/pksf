package loan.backend.officer;

import jakarta.validation.Valid;
import loan.backend.common.web.SortWhitelist;
import loan.backend.config.AccessRules;
import loan.backend.officer.dto.CreateOfficerRequest;
import loan.backend.officer.dto.OfficerResponse;
import loan.backend.officer.dto.OfficerStatusRequest;
import loan.backend.officer.dto.UpdateOfficerRequest;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequiredArgsConstructor
@PreAuthorize(AccessRules.READ_ALL)
public class OfficerController {

    private static final Set<String> SORTABLE =
            Set.of("id", "employeeCode", "fullName", "status", "joinedOn", "createdAt");

    private final OfficerService officerService;

    @GetMapping("/branches/{branchId}/officers")
    public Page<OfficerResponse> byBranch(@PathVariable Long branchId,
                                          @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return officerService.findByBranch(branchId, SortWhitelist.check(pageable, SORTABLE));
    }

    @PostMapping("/branches/{branchId}/officers")
    @PreAuthorize(AccessRules.MANAGE_ALL)
    @ResponseStatus(HttpStatus.CREATED)
    public OfficerResponse create(@PathVariable Long branchId,
                                  @Valid @RequestBody CreateOfficerRequest req) {
        return officerService.create(branchId, req);
    }

    @GetMapping("/officers/{id}")
    public OfficerResponse one(@PathVariable Long id) {
        return officerService.findById(id);
    }

    @PutMapping("/officers/{id}")
    @PreAuthorize(AccessRules.MANAGE_ALL)
    public OfficerResponse update(@PathVariable Long id,
                                  @Valid @RequestBody UpdateOfficerRequest req) {
        return officerService.update(id, req);
    }

    @PatchMapping("/officers/{id}/status")
    @PreAuthorize(AccessRules.MANAGE_ALL)
    public OfficerResponse changeStatus(@PathVariable Long id,
                                        @Valid @RequestBody OfficerStatusRequest req) {
        return officerService.changeStatus(id, req);
    }
}
