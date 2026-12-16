package ApiLayer;

import ServiceLayer.account.Account;
import DataLayer.query.ShiftQueries;
import DataLayer.query.ShiftQueries.Availability;
import DataLayer.query.ShiftQueries.Candidate;
import DataLayer.query.ShiftQueries.MyShift;
import DataLayer.query.ShiftQueries.Week;
import DomainLayer.ShiftController;
import ServiceLayer.ShiftOperations;
import ServiceLayer.ShiftOperations.ShiftKey;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.HttpStatus;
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

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

/** A week starts on Sunday. Its shifts are numbered 0 (Sunday morning) to 13 (Saturday evening). */
@RestController
@RequestMapping("/api/v1/shifts")
@Tag(name = "Shifts")
public class ShiftApi {
    private static final String WEEK = "/branches/{branchId}/weeks/{weekStart}";
    private static final String MANAGER = "hasAuthority('SHIFTS_MANAGE')";
    private static final String EVERYBODY = "isAuthenticated()";

    private final ShiftQueries queries;
    private final ShiftOperations operations;
    private final ShiftController shifts;

    public ShiftApi(ShiftQueries queries, ShiftOperations operations, ShiftController shifts) {
        this.queries = queries;
        this.operations = operations;
        this.shifts = shifts;
    }

    public record AssignRequest(@NotBlank String username, @NotBlank String role) {}

    public record MoveRequest(@NotNull @Min(0) @Max(13) Integer toShift) {}

    public record RequirementRequest(@NotNull @Min(0) @Max(50) Integer amount) {}

    public record ShiftRequest(@NotNull LocalTime startTime, @NotNull LocalTime endTime, boolean closed) {}

    public record AvailabilityOpenRequest(@NotNull Boolean open) {}

    public record AvailabilityRequest(@NotNull Set<@NotNull @Min(0) @Max(13) Integer> shifts) {}

    public record HoursRequest(@NotNull LocalTime startTime, @NotNull LocalTime endTime) {}

    @GetMapping(WEEK)
    @PreAuthorize(MANAGER)
    @Operation(summary = "The schedule of one branch for one week")
    public Week week(@PathVariable int branchId, @PathVariable @DateTimeFormat(iso = ISO.DATE) LocalDate weekStart) {
        return queries.findWeek(branchId, weekStart);
    }

    @GetMapping(WEEK + "/{shiftId}/candidates")
    @PreAuthorize(MANAGER)
    @Operation(summary = "Employees who could work in a shift, available ones first")
    public List<Candidate> candidates(@PathVariable int branchId, @PathVariable @DateTimeFormat(iso = ISO.DATE) LocalDate weekStart,
                                      @PathVariable int shiftId, @RequestParam(required = false) String role) {
        return queries.findCandidates(branchId, weekStart, shiftId, role);
    }

    @PostMapping(WEEK + "/{shiftId}/employees")
    @PreAuthorize(MANAGER)
    @Operation(summary = "Assign an employee to a shift")
    public Week assign(@PathVariable int branchId, @PathVariable @DateTimeFormat(iso = ISO.DATE) LocalDate weekStart, @PathVariable int shiftId,
                       @Valid @RequestBody AssignRequest request) {
        return operations.assign(new ShiftKey(branchId, weekStart, shiftId), request.username(), request.role());
    }

    @DeleteMapping(WEEK + "/{shiftId}/employees/{username}")
    @PreAuthorize(MANAGER)
    public Week unassign(@PathVariable int branchId, @PathVariable @DateTimeFormat(iso = ISO.DATE) LocalDate weekStart, @PathVariable int shiftId,
                         @PathVariable String username) {
        return operations.unassign(new ShiftKey(branchId, weekStart, shiftId), username);
    }

    @PostMapping(WEEK + "/{shiftId}/employees/{username}/move")
    @PreAuthorize(MANAGER)
    @Operation(summary = "Move an employee to another shift of the same week")
    public Week move(@PathVariable int branchId, @PathVariable @DateTimeFormat(iso = ISO.DATE) LocalDate weekStart, @PathVariable int shiftId,
                     @PathVariable String username, @Valid @RequestBody MoveRequest request) {
        return operations.move(new ShiftKey(branchId, weekStart, shiftId), request.toShift(), username);
    }

    @PutMapping(WEEK + "/{shiftId}/requirements/{role}")
    @PreAuthorize(MANAGER)
    @Operation(summary = "Set how many employees of a role the shift needs")
    public Week setRequirement(@PathVariable int branchId, @PathVariable @DateTimeFormat(iso = ISO.DATE) LocalDate weekStart, @PathVariable int shiftId,
                               @PathVariable String role, @Valid @RequestBody RequirementRequest request) {
        return operations.setRequirement(new ShiftKey(branchId, weekStart, shiftId), role, request.amount());
    }

    @PutMapping(WEEK + "/{shiftId}")
    @PreAuthorize(MANAGER)
    @Operation(summary = "Change the hours of a shift or close the branch in this shift")
    public Week update(@PathVariable int branchId, @PathVariable @DateTimeFormat(iso = ISO.DATE) LocalDate weekStart, @PathVariable int shiftId,
                       @Valid @RequestBody ShiftRequest request) {
        return operations.update(new ShiftKey(branchId, weekStart, shiftId), request.startTime(), request.endTime(), request.closed());
    }

    @PostMapping(WEEK + "/publication")
    @PreAuthorize(MANAGER)
    @Operation(summary = "Publish the week. Every open shift must be staffed exactly as required")
    public Week publish(@PathVariable int branchId, @PathVariable @DateTimeFormat(iso = ISO.DATE) LocalDate weekStart) {
        return operations.publish(branchId, weekStart);
    }

    @PutMapping("/branches/{branchId}/availability-open")
    @PreAuthorize(MANAGER)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Allow or stop availability changes of the employees")
    public void setAvailabilityOpen(@PathVariable int branchId, @Valid @RequestBody AvailabilityOpenRequest request) {
        operations.setAvailabilityOpen(branchId, request.open());
    }

    @GetMapping("/mine")
    @PreAuthorize(EVERYBODY)
    @Operation(summary = "Own published shifts. Without dates: the last 30 and the next 14 days")
    public List<MyShift> myShifts(@AuthenticationPrincipal Account user, @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate from,
                                  @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate to) {
        return queries.findShiftsOf(user.username(), from == null ? LocalDate.now().minusDays(30) : from, to == null ? LocalDate.now().plusDays(14) : to);
    }

    @PutMapping("/mine/{weekStart}/{shiftId}/hours")
    @PreAuthorize(EVERYBODY)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Report the hours worked in an own shift")
    public void reportHours(@AuthenticationPrincipal Account user, @PathVariable @DateTimeFormat(iso = ISO.DATE) LocalDate weekStart,
                            @PathVariable int shiftId, @Valid @RequestBody HoursRequest request) {
        shifts.reportHours(user.username(), weekStart, shiftId, request.startTime(), request.endTime());
    }

    @GetMapping("/mine/availability")
    @PreAuthorize(EVERYBODY)
    @Operation(summary = "Own availability for next week")
    public Availability availability(@AuthenticationPrincipal Account user) {
        return queries.findAvailability(user.username(), user.branchId());
    }

    @PutMapping("/mine/availability")
    @PreAuthorize(EVERYBODY)
    @Operation(summary = "Replace the own availability for next week")
    public Availability saveAvailability(@AuthenticationPrincipal Account user, @Valid @RequestBody AvailabilityRequest request) {
        shifts.saveAvailability(user.username(), request.shifts());
        return queries.findAvailability(user.username(), user.branchId());
    }
}
