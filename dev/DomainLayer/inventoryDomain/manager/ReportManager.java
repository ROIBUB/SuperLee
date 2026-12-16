package DomainLayer.inventoryDomain.manager;

import DomainLayer.inventoryDomain.inventory.Category;
import DomainLayer.inventoryDomain.reports.InventoryReport;
import DomainLayer.inventoryDomain.reports.DefectiveItemsReport;
import DomainLayer.inventoryDomain.reports.ProductsToOrderReport;

import DomainLayer.inventoryDomain.inventory.Product;
import DomainLayer.inventoryDomain.inventory.DefectiveItem;
import DomainLayer.repository.inventoryRepo.CategoryRepository;
import DomainLayer.repository.inventoryRepo.DefectiveItemRepository;
import DomainLayer.repository.inventoryRepo.ProductRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class ReportManager {

    private final ProductRepository productRepository;
    private final DefectiveItemRepository defectiveItemRepository;
    private final CategoryRepository categoryRepository;


    public ReportManager(ProductRepository productRepository,
                         DefectiveItemRepository defectiveItemRepository,
                         CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.defectiveItemRepository = defectiveItemRepository;
        this.categoryRepository = categoryRepository;
    }

    public InventoryReport createInventoryReport(List<Integer> categories, String createdBy) {
        Set<Product> products = new HashSet<>();
        List<Category> leafCat = new ArrayList<>();
        if (categories == null || categories.isEmpty()) {
            products.addAll(productRepository.findAll());
        } else {
            for (Integer catid : categories) {
                Category currentCat = categoryRepository.findByCategoryId(catid);
                leafCat.addAll(categoryRepository.getLeafChilds(currentCat));
            }
            for (Category cat :leafCat){
                products.addAll(productRepository.findByCategoryleafs(cat.getId()));
            }
        }
        List<Product> uniqueProducts = new ArrayList<>(products);
        return new InventoryReport(createdBy, uniqueProducts);
    }

    public ProductsToOrderReport createProductsToOrderReport(String createdBy) {
        List<Product> records = productRepository.findProductsToOrder();
        return new ProductsToOrderReport(createdBy, records);
    }

    public DefectiveItemsReport createDefectiveItemsReport(LocalDate start, LocalDate end, String createdBy) {
        List<DefectiveItem> records = defectiveItemRepository.findByDateRange(start, end);
        return new DefectiveItemsReport(createdBy, records);
    }

    public List<String> getInventoryReportLines(List<Integer> categories, String createdBy) {
        return createInventoryReport(categories, createdBy).toLines();
    }

    public List<String> getProductsToOrderReportLines(String createdBy) {
        return createProductsToOrderReport(createdBy).toLines();
    }

    public List<String> getDefectiveItemsReportLines(LocalDate start, LocalDate end, String createdBy) {
        return createDefectiveItemsReport(start, end, createdBy).toLines();
    }


}
