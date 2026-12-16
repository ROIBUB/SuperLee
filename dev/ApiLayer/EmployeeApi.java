package ApiLayer;

import ServiceLayer.account.Account;
import DataLayer.query.EmployeeQueries;
import DataLayer.query.EmployeeQueries.BranchRow;
import DataLayer.query.EmployeeQueries.EmployeeRow;
import DataLayer.query.EmployeeQueries.RoleRow;
import DataLayer.query.Page;
import DataLayer.query.PageRequest;
import DomainLayer.LicenseType;
import ServiceLayer.EmployeeOperations;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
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
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/employees")
@Tag(name = "Employees")
@PreAuthorize("hasAuthority('EMPLOYEES_MANAGE')")
public class EmployeeApi {
    private final EmployeeQueries queries;
    private final EmployeeOperations operations;

    public EmployeeApi(EmployeeQueries queries, EmployeeOperations operations) {
        this.queries = queries;
        this.operations = operations;
    }

    public record HireRequest(@NotNull @Pattern(regexp = "[A-Za-z0-9._-]{3,50}", message = "must have 3 to 50 letters, digits, dots, dashes or underscores") String username,
                              @NotBlank @Size(max = 100) String fullName, @NotNull Integer branchId, @NotBlank String role,
                              @NotNull @Size(min = 8, max = 72) String password, @NotNull @Min(34) @Max(1000) Integer hourlySalary,
                              @NotBlank @Size(max = 50) String bankAccount, Set<LicenseType> licenses) {}

    public record NameRequest(@NotBlank @Size(max = 100) String fullName) {}

    public record SalaryRequest(@NotNull @Min(34) @Max(1000) Integer hourlySalary) {}

    public record ContractRequest(@NotNull @Future LocalDate endDate) {}

    public record RoleRequest(@NotBlank @Size(max = 50) String role) {}

    public record NewRoleRequest(@NotNull @Pattern(regexp = "[A-Za-z][A-Za-z ]{1,49}", message = "must have 2 to 50 letters") String name) {}

    public record LicensesRequest(@NotNull Set<LicenseType> licenses) {}

    public record BranchRequest(@NotBlank @Size(max = 100) String city, @NotNull @Min(0) @Max(99) Integer shippingArea,
                                @NotNull @Pattern(regexp = "[0-9+() -]{7,20}", message = "must be a phone number") String phone,
                                @NotBlank @Size(max = 100) String contactName) {}

    @GetMapping
    @Operation(summary = "Search employees of all branches")
    public Page<EmployeeRow> list(@RequestParam(required = false) String search, @RequestParam(required = false) Integer branchId,
                                  @RequestParam(required = false) String role, @RequestParam(required = false) String status,
                                  @Valid @ParameterObject PageRequest page) {
        return queries.findEmployees(search, branchId, role, status, page);
    }

    @GetMapping("/{username}")
    public EmployeeRow get(@PathVariable String username) {
        return queries.findEmployee(username);
    }

    @PostMapping
    @Operation(summary = "Hire an employee")
    public ResponseEntity<Created> hire(@AuthenticationPrincipal Account user, @Valid @RequestBody HireRequest request) {
        operations.hire(user, new EmployeeOperations.NewEmployee(request.username(), request.fullName().strip(), request.branchId(), request.role(), request.password(),
                request.hourlySalary(), request.bankAccount(), request.licenses() == null ? Set.of() : request.licenses()));
        return Created.at("/employees", request.username());
    }

    @PutMapping("/{username}/name")
    public EmployeeRow rename(@PathVariable String username, @Valid @RequestBody NameRequest request) {
        operations.rename(username, request.fullName().strip());
        return queries.findEmployee(username);
    }

    @PutMapping("/{username}/salary")
    public EmployeeRow changeSalary(@PathVariable String username, @Valid @RequestBody SalaryRequest request) {
        operations.changeSalary(username, request.hourlySalary());
        return queries.findEmployee(username);
    }

    @PutMapping("/{username}/contract")
    public EmployeeRow extendContract(@PathVariable String username, @Valid @RequestBody ContractRequest request) {
        operations.extendContract(username, request.endDate());
        return queries.findEmployee(username);
    }

    @PostMapping("/{username}/roles")
    @Operation(summary = "Give an employee another role")
    public EmployeeRow addRole(@AuthenticationPrincipal Account user, @PathVariable String username, @Valid @RequestBody RoleRequest request) {
        operations.addRole(user, username, request.role());
        return queries.findEmployee(username);
    }

    @DeleteMapping("/{username}/roles/{role}")
    public EmployeeRow removeRole(@AuthenticationPrincipal Account user, @PathVariable String username, @PathVariable String role) {
        operations.removeRole(user, username, role);
        return queries.findEmployee(username);
    }

    @PutMapping("/{username}/licenses")
    @Operation(summary = "Replace the driving licences of a driver")
    public EmployeeRow setLicenses(@PathVariable String username, @Valid @RequestBody LicensesRequest request) {
        operations.setLicenses(username, request.licenses());
        return queries.findEmployee(username);
    }

    @PostMapping("/{username}/dismissal")
    @Operation(summary = "Dismiss an employee")
    public EmployeeRow dismiss(@AuthenticationPrincipal Account user, @PathVariable String username) {
        operations.dismiss(user, username);
        return queries.findEmployee(username);
    }

    @GetMapping("/roles")
    public List<RoleRow> roles() {
        return queries.findRoles();
    }

    @PostMapping("/roles")
    @Operation(summary = "Create a role for the schedule. It has no permissions in this system")
    public List<RoleRow> createRole(@AuthenticationPrincipal Account user, @Valid @RequestBody NewRoleRequest request) {
        operations.createRole(user, request.name());
        return queries.findRoles();
    }

    @GetMapping("/branches")
    @PreAuthorize("hasAnyAuthority('EMPLOYEES_MANAGE', 'SHIFTS_MANAGE', 'DELIVERIES_MANAGE')")
    public List<BranchRow> branches() {
        return queries.findBranches();
    }

    @PostMapping("/branches")
    @Operation(summary = "Open a branch with its own empty stock")
    public List<BranchRow> createBranch(@AuthenticationPrincipal Account user, @Valid @RequestBody BranchRequest request) {
        operations.createBranch(user, request.city(), request.shippingArea(), request.phone(), request.contactName());
        return queries.findBranches();
    }
}
