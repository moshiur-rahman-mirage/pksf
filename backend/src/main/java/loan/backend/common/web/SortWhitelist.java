package loan.backend.common.web;

import loan.backend.common.exception.BadRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Cleans and checks ?sort= values.
 * - Blank entries (such as Swagger's empty ["" ] default) are ignored.
 * - Unknown fields are rejected with a 400 instead of a 500.
 * - If nothing usable is left, it sorts by id so paging stays stable.
 */
public final class SortWhitelist {

    private SortWhitelist() {
    }

    public static Pageable check(Pageable pageable, Set<String> allowed) {
        List<Sort.Order> clean = new ArrayList<>();

        for (Sort.Order order : pageable.getSort()) {
            String property = order.getProperty().replaceAll("[\\[\\]\"'\\s]", "");
            if (property.isEmpty()) {
                continue;
            }
            if (!allowed.contains(property)) {
                throw new BadRequestException(
                        "Cannot sort by '" + order.getProperty() + "'. Allowed: "
                                + String.join(", ", allowed)
                                + ". Use the form 'field' or 'field,desc'.");
            }
            clean.add(new Sort.Order(order.getDirection(), property));
        }

        Sort sort = clean.isEmpty() ? Sort.by("id") : Sort.by(clean);
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }
}
