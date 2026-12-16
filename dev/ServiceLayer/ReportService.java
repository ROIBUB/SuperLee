package ServiceLayer;

import DomainLayer.inventoryDomain.manager.ReportManager;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Spring-managed service providing access to various report generation routines.
 */
@Service
public class ReportService {

    private final ReportManager reportManager;

    public ReportService(ReportManager reportManager) {
        this.reportManager = reportManager;
    }

    public List<String> getInventoryReportLines(List<Integer> categories, String createdBy) {
        return reportManager.getInventoryReportLines(categories, createdBy);
    }

    public List<String> getProductsToOrderReportLines(String createdBy) {
        return reportManager.getProductsToOrderReportLines(createdBy);
    }

    public List<String> getDefectiveItemsReportLines(LocalDate start, LocalDate end, String createdBy) {
        return reportManager.getDefectiveItemsReportLines(start, end, createdBy);
    }
}
