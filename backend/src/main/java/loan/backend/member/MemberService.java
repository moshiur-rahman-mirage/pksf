package loan.backend.member;

import loan.backend.audit.AuditPublisher;
import loan.backend.branch.Branch;
import loan.backend.branch.BranchService;
import loan.backend.branch.BranchStatus;
import loan.backend.common.exception.BusinessConflictException;
import loan.backend.common.exception.ResourceNotFoundException;
import loan.backend.member.dto.CreateMemberRequest;
import loan.backend.member.dto.MemberResponse;
import loan.backend.member.dto.UpdateMemberRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class MemberService {

    private final MemberRepository memberRepository;
    private final MemberMapper memberMapper;
    private final BranchService branchService;
    private final AuditPublisher audit;

    @Transactional(readOnly = true)
    public Page<MemberResponse> search(String q, Long branchId, MemberStatus status,
                                       Pageable pageable, boolean canViewPii) {
        return memberRepository
                .findAll(MemberSpecifications.search(q, branchId, status), pageable)
                .map(m -> toResponse(m, canViewPii));
    }

    @Transactional(readOnly = true)
    public MemberResponse findById(Long id, boolean canViewPii) {
        return toResponse(getOrThrow(id), canViewPii);
    }

    public MemberResponse create(CreateMemberRequest req, boolean canViewPii) {
        if (memberRepository.existsByNid(req.nid())) {
            throw new BusinessConflictException("A member with this NID already exists");
        }
        Branch branch = activeBranch(req.branchId());

        Member member = memberMapper.toEntity(req);
        member.setBranch(branch);
        member.setMemberNo(nextMemberNo());

        Member saved = memberRepository.save(member);
        audit.publish("Member", saved.getId(), "CREATE", null, memberMapper.toMaskedResponse(saved));
        return toResponse(saved, canViewPii);
    }

    public MemberResponse update(Long id, UpdateMemberRequest req, boolean canViewPii) {
        Member member = getOrThrow(id);
        MemberResponse before = memberMapper.toMaskedResponse(member);

        if (!member.getBranch().getId().equals(req.branchId())) {
            member.setBranch(activeBranch(req.branchId()));   // branch transfer
        }
        memberMapper.updateEntity(req, member);
        audit.publish("Member", id, "UPDATE", before, memberMapper.toMaskedResponse(member));
        return toResponse(member, canViewPii);
    }

    public MemberResponse changeStatus(Long id, MemberStatus status, boolean canViewPii) {
        Member member = getOrThrow(id);
        MemberResponse before = memberMapper.toMaskedResponse(member);
        member.setStatus(status);
        audit.publish("Member", id, "STATUS_CHANGE", before, memberMapper.toMaskedResponse(member));
        return toResponse(member, canViewPii);
    }

    private Member getOrThrow(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found: " + id));
    }

    private Branch activeBranch(Long branchId) {
        Branch branch = branchService.getOrThrow(branchId);
        if (branch.getStatus() != BranchStatus.ACTIVE) {
            throw new BusinessConflictException("Branch is not active: " + branch.getCode());
        }
        return branch;
    }

    private String nextMemberNo() {
        return String.format("MEM-%08d", memberRepository.nextMemberSeq());
    }

    private MemberResponse toResponse(Member m, boolean canViewPii) {
        return canViewPii ? memberMapper.toResponse(m) : memberMapper.toMaskedResponse(m);
    }
}
