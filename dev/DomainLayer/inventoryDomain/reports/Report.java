package DomainLayer.inventoryDomain.reports;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;


/**
 * Base class for all reports, handling common metadata and line formatting.
 */
public abstract class Report {
    public static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static int nextReportId = 1000;
    private final int reportId;
    private final LocalDate creationDate;
    private final String createdBy;


    protected Report(String createdBy) {
        this.reportId = nextReportId++;
        this.createdBy = createdBy;
        this.creationDate = LocalDate.now();
    }

    public abstract boolean isEmpty();
    protected abstract String getTitle();
    protected abstract List<String> getBodyLines();
    protected abstract String getEmptyMessage();

    public List<String> toLines() {
        List<String> lines = new ArrayList<>();
        lines.add("=== " + getTitle() + " ===");
        lines.add(String.format("Report ID: %d   Date: %s   By: %s",
                reportId,
                creationDate.format(FMT),
                createdBy));
        lines.add("");
        if (isEmpty()) {
            lines.add(getEmptyMessage());
        } else {
            lines.addAll(getBodyLines());
        }
        return lines;
    }
}
