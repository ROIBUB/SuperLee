package ApiLayer;

import DataLayer.query.OrderQueries;
import DataLayer.query.OrderQueries.OrderDetails;
import DataLayer.query.OrderQueries.OrderRow;
import DataLayer.query.OrderQueries.PeriodicDetails;
import DataLayer.query.OrderQueries.PeriodicRow;
import DataLayer.query.Page;
import DataLayer.query.PageRequest;
import DomainLayer.BusinessException;
import ServiceLayer.OrderOperations;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/orders")
@Tag(name = "Orders")
public class OrderApi {
    private static final String MANAGER = "hasAuthority('ORDERS_MANAGE')";
    private static final String RECEIVER = "hasAuthority('ORDERS_RECEIVE')";

    private final OrderQueries queries;
    private final OrderOperations operations;

    public OrderApi(OrderQueries queries, OrderOperations operations) {
        this.queries = queries;
        this.operations = operations;
    }

    public record OrderRequest(@NotNull Integer supplierId, @NotEmpty @Size(max = 200) List<@Valid @NotNull Line> lines) {}

    public record ReceiptLine(@NotNull Integer productId, @NotNull @FutureOrPresent LocalDate expiryDate) {}

    public record ReceiptRequest(@NotEmpty List<@Valid @NotNull ReceiptLine> lines) {}

    public record PeriodicRequest(@NotNull Integer supplierId, @NotEmpty Set<@NotNull DayOfWeek> days, @NotEmpty @Size(max = 200) List<@Valid @NotNull Line> lines) {}

    public record QuantityRequest(@NotNull @Min(1) @Max(10000) Integer quantity) {}

    public record CreatedOrders(Collection<Integer> orderIds) {}

    public record CreatedCount(int created) {}

    @GetMapping
    @PreAuthorize(RECEIVER)
    @Operation(summary = "Search supply orders. Stage: AWAITING_DELIVERY, PLANNED, IN_TRANSIT, READY_TO_RECEIVE, RECEIVED or OPEN_ORDERS")
    public Page<OrderRow> list(@RequestParam(required = false) String search, @RequestParam(required = false) String stage, @RequestParam(required = false) String type,
                               @RequestParam(required = false) Integer supplierId, @Valid @ParameterObject PageRequest page) {
        return queries.findOrders(search, stage, type, supplierId, page);
    }

    @GetMapping("/{id}")
    @PreAuthorize(RECEIVER)
    public OrderDetails get(@PathVariable int id) {
        return queries.findOrder(id);
    }

    @PostMapping
    @PreAuthorize(MANAGER)
    @Operation(summary = "Order products from a supplier. The order then waits for a delivery")
    public ResponseEntity<Created> create(@Valid @RequestBody OrderRequest request) {
        return Created.at("/orders", operations.createOrder(request.supplierId(), Line.byProduct(request.lines())));
    }

    @PostMapping("/shortages")
    @PreAuthorize(MANAGER)
    @Operation(summary = "Order all missing products from the cheapest suppliers")
    public CreatedOrders orderShortages() {
        return new CreatedOrders(operations.createShortageOrders());
    }

    @PostMapping("/{id}/receipt")
    @PreAuthorize(RECEIVER)
    @Operation(summary = "Take a delivered order into the warehouse. Possible only once")
    public OrderDetails receive(@PathVariable int id, @Valid @RequestBody ReceiptRequest request) {
        Map<Integer, LocalDate> dates = new LinkedHashMap<>();
        for (ReceiptLine line : request.lines()) {
            if (dates.put(line.productId(), line.expiryDate()) != null) {
                throw BusinessException.rule("Every product can appear only once");
            }
        }
        operations.receive(id, dates);
        return queries.findOrder(id);
    }

    @GetMapping("/periodic")
    @PreAuthorize(MANAGER)
    public List<PeriodicRow> periodicOrders() {
        return queries.findPeriodicOrders();
    }

    @GetMapping("/periodic/{id}")
    @PreAuthorize(MANAGER)
    public PeriodicDetails periodicOrder(@PathVariable int id) {
        return queries.findPeriodicOrder(id);
    }

    @PostMapping("/periodic")
    @PreAuthorize(MANAGER)
    @Operation(summary = "Create an order that repeats every week")
    public ResponseEntity<Created> createPeriodic(@Valid @RequestBody PeriodicRequest request) {
        return Created.at("/orders/periodic", operations.createPeriodicOrder(request.supplierId(), request.days(), Line.byProduct(request.lines())));
    }

    @PutMapping("/periodic/{id}/products/{productId}")
    @PreAuthorize(MANAGER)
    @Operation(summary = "Add a product to a periodic order or change its quantity")
    public PeriodicDetails setQuantity(@PathVariable int id, @PathVariable int productId, @Valid @RequestBody QuantityRequest request) {
        operations.setPeriodicQuantity(id, productId, request.quantity());
        return queries.findPeriodicOrder(id);
    }

    @DeleteMapping("/periodic/{id}/products/{productId}")
    @PreAuthorize(MANAGER)
    public PeriodicDetails removeProduct(@PathVariable int id, @PathVariable int productId) {
        operations.removePeriodicProduct(id, productId);
        return queries.findPeriodicOrder(id);
    }

    @DeleteMapping("/periodic/{id}")
    @PreAuthorize(MANAGER)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePeriodic(@PathVariable int id) {
        operations.deletePeriodicOrder(id);
    }

    @PostMapping("/periodic/generation")
    @PreAuthorize(MANAGER)
    @Operation(summary = "Order the closed periodic orders that are supplied today")
    public CreatedCount generatePeriodic() {
        return new CreatedCount(operations.generatePeriodicOrders());
    }
}
