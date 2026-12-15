package loan.backend.branch;

import jakarta.validation.Valid;
import loan.backend.branch.dto.BranchResponse;
import loan.backend.branch.dto.CreateBranchRequest;
import loan.backend.branch.dto.UpdateBranchRequest;
import loan.backend.common.web.SortWhitelist;
import loan.backend.config.AccessRules;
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
public class BranchController {

    private static final Set<String> SORTABLE =
            Set.of("id", "code", "name", "status", "openedOn", "createdAt");

    private final BranchService branchService;

    @GetMapping("/pos/{poId}/branches")
    public Page<BranchResponse> byPo(@PathVariable Long poId,
                                     @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return branchService.findByPo(poId, SortWhitelist.check(pageable, SORTABLE));
    }

    @PostMapping("/pos/{poId}/branches")
    @PreAuthorize(AccessRules.MANAGE_ALL)
    @ResponseStatus(HttpStatus.CREATED)
    public BranchResponse create(@PathVariable Long poId,
                                 @Valid @RequestBody CreateBranchRequest req) {
        return branchService.create(poId, req);
    }

    @GetMapping("/branches/{id}")
    public BranchResponse one(@PathVariable Long id) {
        return branchService.findById(id);
    }

    @PutMapping("/branches/{id}")
    @PreAuthorize(AccessRules.MANAGE_ALL)
    public BranchResponse update(@PathVariable Long id,
                                 @Valid @RequestBody UpdateBranchRequest req) {
        return branchService.update(id, req);
    }
}
