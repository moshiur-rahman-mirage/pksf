package loan.backend.member;

import jakarta.validation.Valid;
import loan.backend.common.web.SortWhitelist;
import loan.backend.config.AccessRules;
import loan.backend.member.dto.CreateMemberRequest;
import loan.backend.member.dto.MemberResponse;
import loan.backend.member.dto.MemberStatusRequest;
import loan.backend.member.dto.UpdateMemberRequest;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/members")
@RequiredArgsConstructor
@PreAuthorize(AccessRules.READ_ALL)
public class MemberController {

    private static final Set<String> SORTABLE =
            Set.of("id", "memberNo", "nameEn", "dob", "status", "createdAt");

    private final MemberService memberService;

    @GetMapping
    public Page<MemberResponse> search(@RequestParam(required = false) String q,
                                       @RequestParam(required = false) Long branchId,
                                       @RequestParam(required = false) MemberStatus status,
                                       @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable,
                                       Authentication auth) {
        return memberService.search(q, branchId, status,
                SortWhitelist.check(pageable, SORTABLE), canViewPii(auth));
    }

    @GetMapping("/{id}")
    public MemberResponse one(@PathVariable Long id, Authentication auth) {
        return memberService.findById(id, canViewPii(auth));
    }

    @PostMapping
    @PreAuthorize(AccessRules.MANAGE_ALL)
    @ResponseStatus(HttpStatus.CREATED)
    public MemberResponse create(@Valid @RequestBody CreateMemberRequest req, Authentication auth) {
        return memberService.create(req, canViewPii(auth));
    }

    @PutMapping("/{id}")
    @PreAuthorize(AccessRules.MANAGE_ALL)
    public MemberResponse update(@PathVariable Long id,
                                 @Valid @RequestBody UpdateMemberRequest req,
                                 Authentication auth) {
        return memberService.update(id, req, canViewPii(auth));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(AccessRules.MANAGE_ALL)
    public MemberResponse changeStatus(@PathVariable Long id,
                                       @Valid @RequestBody MemberStatusRequest req,
                                       Authentication auth) {
        return memberService.changeStatus(id, req.status(), canViewPii(auth));
    }

    /** Only PKSF_ADMIN sees the full NID (FR-MEM-08); everyone else gets the last 4 digits. */
    private boolean canViewPii(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PKSF_ADMIN"));
    }
}
