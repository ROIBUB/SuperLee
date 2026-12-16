package ApiLayer;

import ServiceLayer.account.Account;
import ServiceLayer.DashboardService;
import ServiceLayer.DashboardService.Dashboard;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@Tag(name = "Dashboard")
public class DashboardApi {
    private final DashboardService dashboard;

    public DashboardApi(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping
    @Operation(summary = "Key figures of the current user. Sections without permission are null")
    public Dashboard load(@AuthenticationPrincipal Account user, @RequestParam(defaultValue = "14") @Min(7) @Max(90) int trendDays) {
        return dashboard.load(user, trendDays);
    }
}
