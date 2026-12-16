package loan.backend.po;

import jakarta.validation.Valid;
import loan.backend.common.web.SortWhitelist;
import loan.backend.config.AccessRules;
import loan.backend.po.dto.CreatePoRequest;
import loan.backend.po.dto.PoResponse;
import loan.backend.po.dto.PoStatusRequest;
import loan.backend.po.dto.UpdatePoRequest;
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
@RequestMapping("/pos")
@RequiredArgsConstructor
@PreAuthorize(AccessRules.READ_ALL)
public class PoController {

    private static final Set<String> SORTABLE =
            Set.of("id", "code", "name", "district", "type", "status", "joinedOn", "createdAt");

    private final PoService poService;

    @GetMapping
    public Page<PoResponse> search(@RequestParam(required = false) String q,
                                   @RequestParam(required = false) String name,
                                   @RequestParam(required = false) String code,
                                   @RequestParam(required = false) String district,
                                   @RequestParam(required = false) POStatus status,
                                   @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return poService.search(q, name, code, district, status,
                SortWhitelist.check(pageable, SORTABLE));
    }

    @GetMapping("/{id}")
    public PoResponse one(@PathVariable Long id) {
        return poService.findById(id);
    }

    @PostMapping
    @PreAuthorize(AccessRules.MANAGE_ALL)
    @ResponseStatus(HttpStatus.CREATED)
    public PoResponse create(@Valid @RequestBody CreatePoRequest req) {
        return poService.create(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize(AccessRules.MANAGE_ALL)
    public PoResponse update(@PathVariable Long id, @Valid @RequestBody UpdatePoRequest req) {
        return poService.update(id, req);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(AccessRules.MANAGE_ALL)
    public PoResponse changeStatus(@PathVariable Long id, @Valid @RequestBody PoStatusRequest req) {
        return poService.changeStatus(id, req.status());
    }
}
