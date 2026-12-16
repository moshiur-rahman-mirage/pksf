package loan.backend.po;

import loan.backend.common.exception.BusinessConflictException;
import loan.backend.common.exception.ResourceNotFoundException;
import loan.backend.po.dto.CreatePoRequest;
import loan.backend.po.dto.PoResponse;
import loan.backend.po.dto.UpdatePoRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class PoService {

    private final PoRepository poRepository;
    private final PoMapper poMapper;

    @Transactional(readOnly = true)
    public Page<PoResponse> search(String q, String name, String code, String district,
                                   POStatus status, Pageable pageable) {
        return poRepository
                .findAll(PoSpecifications.search(q, name, code, district, status), pageable)
                .map(poMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public PoResponse findById(Long id) {
        return poMapper.toResponse(getOrThrow(id));
    }

    public PoResponse create(CreatePoRequest req) {
        if (poRepository.existsByCode(req.code())) {
            throw new BusinessConflictException("PO code already in use: " + req.code());
        }
        if (hasText(req.registrationNo()) && poRepository.existsByRegistrationNo(req.registrationNo())) {
            throw new BusinessConflictException("Registration number already in use");
        }
        return poMapper.toResponse(poRepository.save(poMapper.toEntity(req)));
    }

    public PoResponse update(Long id, UpdatePoRequest req) {
        PO po = getOrThrow(id);
        if (hasText(req.registrationNo())
                && poRepository.existsByRegistrationNoAndIdNot(req.registrationNo(), id)) {
            throw new BusinessConflictException("Registration number already in use");
        }
        poMapper.updateEntity(req, po);
        return poMapper.toResponse(po);
    }

    public PoResponse changeStatus(Long id, POStatus status) {
        PO po = getOrThrow(id);
        po.setStatus(status);
        return poMapper.toResponse(po);
    }

    /** Used by other services (e.g. branches) that need a PO entity. */
    @Transactional(readOnly = true)
    public PO getOrThrow(Long id) {
        return poRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PO not found: " + id));
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
