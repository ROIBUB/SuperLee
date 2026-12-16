package ApiLayer;

import ServiceLayer.account.Account;
import ServiceLayer.account.Permission;
import DataLayer.query.Page;
import DataLayer.query.PageRequest;
import DataLayer.query.ProductQueries;
import DataLayer.query.ProductQueries.CategoryRow;
import DataLayer.query.ProductQueries.ProductDetails;
import DataLayer.query.ProductQueries.ProductRow;
import ServiceLayer.StockOperations;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Products")
public class ProductApi {
    private final ProductQueries queries;
    private final StockOperations operations;

    public ProductApi(ProductQueries queries, StockOperations operations) {
        this.queries = queries;
        this.operations = operations;
    }

    public record ProductRequest(@NotBlank @Size(max = 100) String name, @NotBlank @Size(max = 100) String manufacturer,
                                 @NotBlank @Size(max = 50) String category, @NotBlank @Size(max = 50) String subCategory, @NotBlank @Size(max = 50) String productType,
                                 @NotNull @Min(0) @Max(100000) Integer minQuantity, @NotNull @DecimalMin("0.01") @DecimalMax("100000") Double price,
                                 @NotNull @DecimalMin("0.001") @DecimalMax("1000") Double unitWeight) {}

    public record PriceRequest(@NotNull @DecimalMin("0.01") @DecimalMax("100000") Double price) {}

    public record MinimumRequest(@NotNull @Min(0) @Max(100000) Integer minQuantity) {}

    public record CalculationRequest(@NotNull @Min(0) @Max(100000) Integer reserve) {}

    @GetMapping("/products")
    @PreAuthorize("hasAuthority('PRODUCTS_VIEW')")
    @Operation(summary = "Search products. Status: OK, LOW, OUT_OF_STOCK or BELOW_MINIMUM")
    public Page<ProductRow> list(@RequestParam(required = false) String search, @RequestParam(required = false) Integer categoryId,
                                 @RequestParam(required = false) String status, @Valid @ParameterObject PageRequest page) {
        return queries.findProducts(search, categoryId, status, page);
    }

    @GetMapping("/products/{id}")
    @PreAuthorize("hasAuthority('PRODUCTS_VIEW')")
    @Operation(summary = "A product with stock, price history, discounts and, if permitted, supplier prices")
    public ProductDetails get(@AuthenticationPrincipal Account user, @PathVariable int id) {
        return queries.findDetails(id, user.may(Permission.SUPPLIERS_MANAGE));
    }

    @PostMapping("/products")
    @PreAuthorize("hasAuthority('PRODUCTS_MANAGE')")
    public ResponseEntity<Created> create(@Valid @RequestBody ProductRequest p) {
        return Created.at("/products", operations.createProduct(new StockOperations.NewProduct(p.name().strip(), p.manufacturer().strip(), p.category().strip(),
                p.subCategory().strip(), p.productType().strip(), p.minQuantity(), p.price(), p.unitWeight())));
    }

    @PutMapping("/products/{id}/price")
    @PreAuthorize("hasAuthority('PRODUCTS_MANAGE')")
    @Operation(summary = "Change the base price. Active discounts are applied to the new price")
    public ProductRow changePrice(@PathVariable int id, @Valid @RequestBody PriceRequest request) {
        operations.changePrice(id, request.price());
        return queries.findProduct(id);
    }

    @PutMapping("/products/{id}/minimum")
    @PreAuthorize("hasAuthority('SHORTAGES_MANAGE')")
    public ProductRow setMinimum(@PathVariable int id, @Valid @RequestBody MinimumRequest request) {
        operations.setMinimum(id, request.minQuantity());
        return queries.findProduct(id);
    }

    @PostMapping("/products/{id}/minimum/calculation")
    @PreAuthorize("hasAuthority('SHORTAGES_MANAGE')")
    @Operation(summary = "Set the minimum to the average daily sales of the last month plus a reserve")
    public ProductRow calculateMinimum(@PathVariable int id, @Valid @RequestBody CalculationRequest request) {
        operations.calculateMinimum(id, request.reserve());
        return queries.findProduct(id);
    }

    @DeleteMapping("/products/{id}")
    @PreAuthorize("hasAuthority('PRODUCTS_MANAGE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a product without stock and open orders")
    public void delete(@PathVariable int id) {
        operations.deleteProduct(id);
    }

    @GetMapping("/categories")
    @PreAuthorize("hasAuthority('PRODUCTS_VIEW')")
    @Operation(summary = "All categories of the three levels with their number of products")
    public List<CategoryRow> categories() {
        return queries.findCategories();
    }
}
