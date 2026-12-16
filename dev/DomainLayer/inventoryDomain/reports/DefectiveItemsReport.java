package DomainLayer.inventoryDomain.reports;

import java.util.ArrayList;
import java.util.List;
import DomainLayer.inventoryDomain.inventory.DefectiveItem;

/**
 * Report listing all defective items recorded within a snapshot.
 * Inherits common report formatting from the base Report class.
 */
public class DefectiveItemsReport extends Report {
    private List<DefectiveItem> snapshot;

    public DefectiveItemsReport(String createdBy, List<DefectiveItem> defectiveItems) {
        super(createdBy);
        this.snapshot = List.copyOf(defectiveItems);
    }

    @Override public boolean isEmpty() {
        return snapshot.isEmpty();
    }

    @Override protected String getTitle() {
        return "Defective Items Report";
    }

    @Override protected List<String> getBodyLines() {
        List<String> body = new ArrayList<>();
        for (DefectiveItem di : snapshot) {

            body.add("Item ID: " + di.getItemId());
            body.add("Product ID: " + di.getProductId());
            body.add("Defect Type : " + di.getDefectType());
            body.add("Report Date : " + di.getDefectDate());
            body.add("-------------------------------");
        }
        return body;
    }

    @Override protected String getEmptyMessage() {
        return "No defective items in the given range.";
    }

}


