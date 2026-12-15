package loan.backend.product;

import jakarta.validation.Valid;
import loan.backend.common.web.SortWhitelist;
import loan.backend.config.AccessRules;
import loan.backend.product.dto.CreateProductRequest;
import loan.backend.product.dto.PreviewRequest;
import loan.backend.product.dto.PreviewResponse;
import loan.backend.product.dto.ProductResponse;
import loan.backend.product.dto.ProductStatusRequest;
import loan.backend.product.dto.UpdateProductRequest;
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
@RequestMapping("/loan-products")
@RequiredArgsConstructor
@PreAuthorize(AccessRules.READ_ALL)
public class ProductController {

    private static final Set<String> SORTABLE =
            Set.of("id", "code", "name", "minAmount", "maxAmount", "ratePa",
                    "interestMethod", "frequency", "status", "createdAt");

    private final ProductService productService;

    @GetMapping
    public Page<ProductResponse> search(@RequestParam(required = false) String name,
                                        @RequestParam(required = false) String code,
                                        @RequestParam(required = false) ProductStatus status,
                                        @RequestParam(required = false) InterestMethod method,
                                        @RequestParam(required = false) InstallmentFrequency frequency,
                                        @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return productService.search(name, code, status, method, frequency,
                SortWhitelist.check(pageable, SORTABLE));
    }

    @GetMapping("/{id}")
    public ProductResponse one(@PathVariable Long id) {
        return productService.findById(id);
    }

    @PostMapping
    @PreAuthorize(AccessRules.MANAGE_ALL)
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody CreateProductRequest req) {
        return productService.create(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize(AccessRules.MANAGE_ALL)
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody UpdateProductRequest req) {
        return productService.update(id, req);
    }

    /** Read-only: calculates a sample schedule and saves nothing, so it uses the read access rule. */
    @PostMapping("/{id}/preview")
    public PreviewResponse preview(@PathVariable Long id, @Valid @RequestBody PreviewRequest req) {
        return productService.preview(id, req);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(AccessRules.MANAGE_ALL)
    public ProductResponse changeStatus(@PathVariable Long id, @Valid @RequestBody ProductStatusRequest req) {
        return productService.changeStatus(id, req.status());
    }
}
