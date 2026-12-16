package ApiLayer;

import DataLayer.query.Page;
import DataLayer.query.PageRequest;
import DataLayer.query.ProductQueries;
import DataLayer.query.ProductQueries.DefectRow;
import DataLayer.query.ProductQueries.DiscountRow;
import DataLayer.query.ProductQueries.ProductDetails;
import DataLayer.query.ProductQueries.ProductSales;
import DataLayer.query.ProductQueries.SaleDetails;
import DataLayer.query.ProductQueries.SaleRow;
import DataLayer.query.ProductQueries.ShortageRow;
import DomainLayer.inventoryDomain.discount.DiscountTargetType;
import DomainLayer.inventoryDomain.inventory.LocationType;
import ServiceLayer.StockOperations;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/inventory")
@Tag(name = "Inventory")
@Validated
public class InventoryApi {
    private final ProductQueries queries;
    private final StockOperations operations;

    public InventoryApi(ProductQueries queries, StockOperations operations) {
        this.queries = queries;
        this.operations = operations;
    }

    public record MoveRequest(@NotNull Integer productId, @NotNull @Min(1) @Max(10000) Integer quantity) {}

    public record DefectRequest(@NotNull Integer productId, @NotNull LocationType location, LocalDate expiryDate,
                                @NotNull @Min(1) @Max(1000) Integer quantity, @NotBlank @Size(max = 100) String defectType,
                                @NotBlank @Size(max = 500) String description) {}

    public record DiscountRequest(@NotNull DiscountTargetType targetType, @NotNull Integer targetId, @NotNull @Min(1) @Max(99) Integer percent,
                                  @NotNull LocalDate startDate, @NotNull LocalDate endDate) {}

    @GetMapping("/shortages")
    @PreAuthorize("hasAuthority('SHORTAGES_MANAGE')")
    @Operation(summary = "Products that reached their minimum quantity")
    public List<ShortageRow> shortages() {
        return queries.findShortages();
    }

    @PostMapping("/moves")
    @PreAuthorize("hasAuthority('STOCK_MANAGE')")
    @Operation(summary = "Move units from the warehouse to the store, those that expire first")
    public ProductDetails moveToStore(@Valid @RequestBody MoveRequest request) {
        operations.moveToStore(request.productId(), request.quantity());
        return queries.findDetails(request.productId(), false);
    }

    @GetMapping("/defects")
    @PreAuthorize("hasAuthority('STOCK_MANAGE')")
    public Page<DefectRow> defects(@RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate from,
                                   @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate to, @Valid @ParameterObject PageRequest page) {
        return queries.findDefects(from, to, page);
    }

    @PostMapping("/defects")
    @PreAuthorize("hasAuthority('STOCK_MANAGE')")
    @Operation(summary = "Report defective units. They leave the stock")
    public ProductDetails reportDefects(@Valid @RequestBody DefectRequest request) {
        operations.reportDefects(request.productId(), request.location().name(), request.expiryDate(), request.quantity(),
                request.defectType().strip(), request.description().strip());
        return queries.findDetails(request.productId(), false);
    }

    @GetMapping("/sales")
    @PreAuthorize("hasAuthority('SALES_MANAGE')")
    public Page<SaleRow> sales(@RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate from,
                               @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate to, @Valid @ParameterObject PageRequest page) {
        return queries.findSales(from, to, page);
    }

    @GetMapping("/sales/{id}")
    @PreAuthorize("hasAuthority('SALES_MANAGE')")
    public SaleDetails sale(@PathVariable int id) {
        return queries.findSale(id);
    }

    @PostMapping("/sales")
    @PreAuthorize("hasAuthority('SALES_MANAGE')")
    @Operation(summary = "Sell units from the store at the current price")
    public ResponseEntity<Created> sell(@Valid @RequestBody LinesRequest request) {
        return Created.at("/inventory/sales", operations.sell(request.byProduct()));
    }

    public record LinesRequest(@NotEmpty @Size(max = 200) List<@Valid @NotNull Line> lines) {
        java.util.Map<Integer, Integer> byProduct() {
            return Line.byProduct(lines);
        }
    }

    @GetMapping("/sales/statistics")
    @PreAuthorize("hasAuthority('SALES_REPORTS')")
    @Operation(summary = "Units sold per product, best sellers first and unsold products last")
    public List<ProductSales> statistics(@RequestParam(defaultValue = "30") @Min(1) @Max(366) int days) {
        return queries.findSalesByProduct(days);
    }

    @GetMapping("/discounts")
    @PreAuthorize("hasAuthority('PRODUCTS_VIEW')")
    public List<DiscountRow> discounts() {
        return queries.findDiscounts();
    }

    @PostMapping("/discounts")
    @PreAuthorize("hasAuthority('PRODUCTS_MANAGE')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Plan a discount for a product or a category")
    public List<DiscountRow> createDiscount(@Valid @RequestBody DiscountRequest request) {
        operations.createDiscount(request.targetType(), request.targetId(), request.percent(), request.startDate(), request.endDate());
        return queries.findDiscounts();
    }
}
