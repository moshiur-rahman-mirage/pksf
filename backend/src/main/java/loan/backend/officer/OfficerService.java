package loan.backend.officer;

import loan.backend.branch.Branch;
import loan.backend.branch.BranchService;
import loan.backend.branch.BranchStatus;
import loan.backend.common.exception.BadRequestException;
import loan.backend.common.exception.BusinessConflictException;
import loan.backend.common.exception.ResourceNotFoundException;
import loan.backend.officer.dto.CreateOfficerRequest;
import loan.backend.officer.dto.OfficerResponse;
import loan.backend.officer.dto.OfficerStatusRequest;
import loan.backend.officer.dto.UpdateOfficerRequest;
import loan.backend.user.entity.User;
import loan.backend.user.enums.UserRole;
import loan.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class OfficerService {

    private final FieldOfficerRepository officerRepository;
    private final OfficerMapper officerMapper;
    private final BranchService branchService;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public Page<OfficerResponse> findByBranch(Long branchId, Pageable pageable) {
        branchService.getOrThrow(branchId);   // 404 if the branch does not exist
        return officerRepository.findByBranchId(branchId, pageable).map(officerMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public OfficerResponse findById(Long id) {
        return officerMapper.toResponse(getOrThrow(id));
    }

    public OfficerResponse create(Long branchId, CreateOfficerRequest req) {
        Branch branch = branchService.getOrThrow(branchId);
        if (branch.getStatus() != BranchStatus.ACTIVE) {
            throw new BusinessConflictException("Cannot add an officer to an inactive branch");
        }

        User user = userRepository.findById(req.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + req.userId()));
        if (user.getRole() != UserRole.FIELD_OFFICER) {
            throw new BadRequestException("User must have the FIELD_OFFICER role");
        }
        if (!user.isEnabled()) {
            throw new BusinessConflictException("User account is disabled");
        }
        if (officerRepository.existsByUserId(user.getId())) {
            throw new BusinessConflictException("User is already linked to a field officer");
        }
        if (officerRepository.existsByEmployeeCode(req.employeeCode())) {
            throw new BusinessConflictException("Employee code already used: " + req.employeeCode());
        }

        FieldOfficer officer = officerMapper.toEntity(req);
        officer.setUser(user);
        officer.setBranch(branch);
        return officerMapper.toResponse(officerRepository.save(officer));
    }

    public OfficerResponse update(Long id, UpdateOfficerRequest req) {
        FieldOfficer officer = getOrThrow(id);
        officerMapper.updateEntity(req, officer);
        return officerMapper.toResponse(officer);
    }

    public OfficerResponse changeStatus(Long id, OfficerStatusRequest req) {
        FieldOfficer officer = getOrThrow(id);
        officer.setStatus(req.status());
        return officerMapper.toResponse(officer);
    }

    /** Used by other services that need a FieldOfficer entity. */
    @Transactional(readOnly = true)
    public FieldOfficer getOrThrow(Long id) {
        return officerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Field officer not found: " + id));
    }
}
