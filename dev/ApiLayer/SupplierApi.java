package ApiLayer;

import DataLayer.query.OrderQueries;
import DataLayer.query.OrderQueries.SupplierDetails;
import DataLayer.query.OrderQueries.SupplierRow;
import DataLayer.query.Page;
import DataLayer.query.PageRequest;
import ServiceLayer.OrderOperations;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.DayOfWeek;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/suppliers")
@Tag(name = "Suppliers")
@PreAuthorize("hasAuthority('SUPPLIERS_MANAGE')")
public class SupplierApi {
    private final OrderQueries queries;
    private final OrderOperations operations;

    public SupplierApi(OrderQueries queries, OrderOperations operations) {
        this.queries = queries;
        this.operations = operations;
    }

    public record SupplierRequest(@NotBlank @Size(max = 100) String name, boolean hasDelivery, @NotEmpty Set<@NotNull DayOfWeek> supplyDays,
                                  @NotNull @Min(0) @Max(99) Integer shipmentArea) {}

    public record CatalogRequest(@NotNull Integer productId, @NotNull @DecimalMin("0.01") @DecimalMax("100000") Double price) {}

    public record AgreementRequest(@NotNull Integer productId, @NotNull @Min(1) @Max(100000) Integer minQuantity,
                                   @NotNull @DecimalMin("0.1") @DecimalMax("99") Double discountPercent) {}

    @GetMapping
    public Page<SupplierRow> list(@RequestParam(required = false) String search, @Valid @ParameterObject PageRequest page) {
        return queries.findSuppliers(search, page);
    }

    @GetMapping("/{id}")
    @Operation(summary = "A supplier with catalog and quantity discounts")
    public SupplierDetails get(@PathVariable int id) {
        return queries.findSupplier(id);
    }

    @PostMapping
    public ResponseEntity<Created> create(@Valid @RequestBody SupplierRequest request) {
        return Created.at("/suppliers", operations.createSupplier(request.name().strip(), request.hasDelivery(), request.supplyDays(), request.shipmentArea()));
    }

    @PostMapping("/{id}/products")
    @Operation(summary = "Add a product to the catalog of the supplier")
    public SupplierDetails addProduct(@PathVariable int id, @Valid @RequestBody CatalogRequest request) {
        operations.addCatalogProduct(id, request.productId(), request.price());
        return queries.findSupplier(id);
    }

    @PostMapping("/{id}/discounts")
    @Operation(summary = "Add a quantity discount for a product of the supplier")
    public SupplierDetails addDiscount(@PathVariable int id, @Valid @RequestBody AgreementRequest request) {
        operations.addSupplierDiscount(id, request.productId(), request.minQuantity(), request.discountPercent());
        return queries.findSupplier(id);
    }
}
