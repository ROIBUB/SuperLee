package ApiLayer;

import DataLayer.query.DeliveryQueries;
import DataLayer.query.DeliveryQueries.DeliveryDetails;
import DataLayer.query.DeliveryQueries.DeliveryRow;
import DataLayer.query.DeliveryQueries.DriverOption;
import DataLayer.query.DeliveryQueries.DriverRow;
import DataLayer.query.DeliveryQueries.TruckOption;
import DataLayer.query.DeliveryQueries.TruckRow;
import DataLayer.query.DeliveryQueries.WaitingOrder;
import DataLayer.query.Page;
import DataLayer.query.PageRequest;
import DomainLayer.DeliveryManager.OrderKey;
import DomainLayer.LicenseType;
import DomainLayer.Shift;
import ServiceLayer.DeliveryOperations;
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
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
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

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Logistics")
@PreAuthorize("hasAuthority('DELIVERIES_MANAGE')")
public class DeliveryApi {
    private final DeliveryQueries queries;
    private final DeliveryOperations operations;

    public DeliveryApi(DeliveryQueries queries, DeliveryOperations operations) {
        this.queries = queries;
        this.operations = operations;
    }

    /** The two shifts of a day. */
    public enum DayShift {
        MORNING, EVENING;

        int shiftId(LocalDate date) {
            return date.getDayOfWeek().getValue() % 7 * 2 + ordinal();
        }

        Shift.shiftType toDomain() {
            return this == MORNING ? Shift.shiftType.morning : Shift.shiftType.evening;
        }
    }

    public record OrderRequest(@NotNull Integer branchId, @NotNull Integer orderId) {}

    public record PlanRequest(@NotNull Integer sourceBranchId, @NotNull LocalDate date, @NotNull DayShift shift,
                              @NotEmpty @Size(max = 100) List<@Valid @NotNull OrderRequest> orders, @NotBlank String truck, @NotBlank String driver) {}

    public record DriverRequest(@NotBlank String truck, @NotBlank String driver) {}

    public record ArrivalRequest(@NotNull Integer branchId) {}

    public record TruckRequest(@NotNull @Pattern(regexp = "[A-Za-z0-9-]{3,15}", message = "must have 3 to 15 letters, digits or dashes") String licensePlate,
                               @NotBlank @Size(max = 100) String model, @NotNull LicenseType requiredLicense,
                               @NotNull @DecimalMin("1") @DecimalMax("100000") Double truckWeight, @NotNull @DecimalMin("1") @DecimalMax("100000") Double maxWeight) {}

    @GetMapping("/deliveries")
    @Operation(summary = "Search deliveries. Status: DRAFT, PLANNED, IN_TRANSIT, COMPLETED or CANCELLED")
    public Page<DeliveryRow> list(@RequestParam(required = false) String search, @RequestParam(required = false) String status,
                                  @RequestParam(required = false) Integer branchId, @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate from,
                                  @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate to, @Valid @ParameterObject PageRequest page) {
        return queries.findDeliveries(search, status, branchId, from, to, page);
    }

    @GetMapping("/deliveries/{id}")
    public DeliveryDetails get(@PathVariable int id) {
        return queries.findDelivery(id);
    }

    @GetMapping("/deliveries/waiting-orders")
    @Operation(summary = "Orders of all branches that wait for a delivery, with the days on which their suppliers deliver")
    public List<WaitingOrder> waitingOrders() {
        return queries.findWaitingOrders();
    }

    @PostMapping("/deliveries/waiting-orders/postponement")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Move the waiting orders of today to the next supply day of their suppliers")
    public void postpone() {
        operations.postponeWaitingOrders();
    }

    @GetMapping("/deliveries/planning/trucks")
    @Operation(summary = "All trucks with their bookings in a shift and the number of free drivers who may drive them")
    public List<TruckOption> truckOptions(@RequestParam int branchId, @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate date, @RequestParam DayShift shift) {
        return queries.findTruckOptions(branchId, date, shift.shiftId(date));
    }

    @GetMapping("/deliveries/planning/drivers")
    @Operation(summary = "Drivers of the shift who hold the licence of the truck")
    public List<DriverOption> driverOptions(@RequestParam int branchId, @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate date, @RequestParam DayShift shift,
                                            @RequestParam String truck) {
        return queries.findDriverOptions(branchId, date, shift.shiftId(date), truck);
    }

    @PostMapping("/deliveries")
    @Operation(summary = "Plan a delivery: orders, date, shift, truck and driver are checked and booked together")
    public ResponseEntity<Created> plan(@Valid @RequestBody PlanRequest request) throws Exception {
        return Created.at("/deliveries", operations.plan(request.sourceBranchId(), request.date(), request.shift().toDomain(),
                request.orders().stream().map(order -> new OrderKey(order.branchId(), order.orderId())).toList(), request.truck(), request.driver()));
    }

    @PostMapping("/deliveries/{id}/orders")
    public DeliveryDetails addOrder(@PathVariable int id, @Valid @RequestBody OrderRequest request) throws Exception {
        operations.addOrder(id, request.branchId(), request.orderId());
        return queries.findDelivery(id);
    }

    @DeleteMapping("/deliveries/{id}/orders/{branchId}/{orderId}")
    public DeliveryDetails removeOrder(@PathVariable int id, @PathVariable int branchId, @PathVariable int orderId) throws Exception {
        operations.removeOrder(id, branchId, orderId);
        return queries.findDelivery(id);
    }

    @PutMapping("/deliveries/{id}/driver")
    @Operation(summary = "Change the truck and driver of a delivery that has not left")
    public DeliveryDetails changeDriver(@PathVariable int id, @Valid @RequestBody DriverRequest request) throws Exception {
        operations.changeDriver(id, request.truck(), request.driver());
        return queries.findDelivery(id);
    }

    @PostMapping("/deliveries/{id}/dispatch")
    @Operation(summary = "The truck leaves")
    public DeliveryDetails dispatch(@PathVariable int id) throws Exception {
        operations.dispatch(id);
        return queries.findDelivery(id);
    }

    @PostMapping("/deliveries/{id}/arrivals")
    @Operation(summary = "The truck reached a branch, which can now receive its orders")
    public DeliveryDetails reportArrival(@PathVariable int id, @Valid @RequestBody ArrivalRequest request) throws Exception {
        operations.reportArrival(id, request.branchId());
        return queries.findDelivery(id);
    }

    @PostMapping("/deliveries/{id}/completion")
    @Operation(summary = "Complete a delivery whose orders have all arrived. Truck and driver are free again")
    public DeliveryDetails complete(@PathVariable int id) throws Exception {
        operations.complete(id);
        return queries.findDelivery(id);
    }

    @PostMapping("/deliveries/{id}/cancellation")
    @Operation(summary = "Cancel a delivery that has not left. Its orders wait for another delivery")
    public DeliveryDetails cancel(@PathVariable int id) throws Exception {
        operations.cancel(id);
        return queries.findDelivery(id);
    }

    @GetMapping("/trucks")
    public List<TruckRow> trucks() {
        return queries.findTrucks();
    }

    @PostMapping("/trucks")
    public ResponseEntity<Created> addTruck(@Valid @RequestBody TruckRequest request) throws Exception {
        operations.addTruck(request.licensePlate().toUpperCase(), request.model().strip(), request.requiredLicense(), request.truckWeight(), request.maxWeight());
        return Created.at("/trucks", request.licensePlate().toUpperCase());
    }

    @DeleteMapping("/trucks/{licensePlate}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a truck that has never been used for a delivery")
    public void removeTruck(@PathVariable String licensePlate) throws Exception {
        operations.removeTruck(licensePlate);
    }

    @GetMapping("/drivers")
    @Operation(summary = "All drivers with their licences and workload")
    public List<DriverRow> drivers() {
        return queries.findDrivers();
    }

    @PostMapping("/drivers/requests")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Ask for as many drivers next week as the periodic orders are expected to need")
    public void requestDrivers() throws Exception {
        operations.requestDrivers();
    }
}
