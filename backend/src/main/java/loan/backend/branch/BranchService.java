package loan.backend.branch;

import loan.backend.branch.dto.BranchResponse;
import loan.backend.branch.dto.CreateBranchRequest;
import loan.backend.branch.dto.UpdateBranchRequest;
import loan.backend.common.exception.BusinessConflictException;
import loan.backend.common.exception.ResourceNotFoundException;
import loan.backend.po.PO;
import loan.backend.po.POStatus;
import loan.backend.po.PoService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BranchService {

    private final BranchRepository branchRepository;
    private final BranchMapper branchMapper;
    private final PoService poService;

    @Transactional(readOnly = true)
    public Page<BranchResponse> findByPo(Long poId, Pageable pageable) {
        poService.getOrThrow(poId);   // 404 if the PO does not exist
        return branchRepository.findByPoId(poId, pageable).map(branchMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public BranchResponse findById(Long id) {
        return branchMapper.toResponse(getOrThrow(id));
    }

    public BranchResponse create(Long poId, CreateBranchRequest req) {
        PO po = poService.getOrThrow(poId);
        if (po.getStatus() != POStatus.ACTIVE) {
            throw new BusinessConflictException("Cannot add a branch to an inactive PO");
        }
        if (branchRepository.existsByPoIdAndCode(poId, req.code())) {
            throw new BusinessConflictException("Branch code already used in this PO: " + req.code());
        }
        Branch branch = branchMapper.toEntity(req);
        branch.setPo(po);
        return branchMapper.toResponse(branchRepository.save(branch));
    }

    public BranchResponse update(Long id, UpdateBranchRequest req) {
        Branch branch = getOrThrow(id);
        branchMapper.updateEntity(req, branch);
        return branchMapper.toResponse(branch);
    }

    /** Used by other services (e.g. members) that need a Branch entity. */
    @Transactional(readOnly = true)
    public Branch getOrThrow(Long id) {
        return branchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found: " + id));
    }
}
