package DomainLayer.repository.inventoryRepo;

import DataLayer.dataAccess.SupplierDao;
import DTO.SupplierDto;
import DomainLayer.inventoryDomain.supplier.Supplier;
import DomainLayer.inventoryDomain.supplier.SupplierProductDiscount;
import DTO.SupplierProductDiscountDto;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.util.*;
import java.util.stream.Collectors;

@Repository
public class SupplierRepository {
    private final SupplierDao dao;
    private final SupplierProductDiscountRepository discountRepo;

    public SupplierRepository(SupplierDao dao, SupplierProductDiscountRepository discountRepo) {
        this.dao = dao;
        this.discountRepo = discountRepo;
    }

    public void save(Supplier supplier) {
        SupplierDto dto = toDto(supplier);
        dao.save(dto);
        supplier.setSupplierID(dto.getSupplierId());
    }


    public void update(Supplier supplier) {
        dao.update(toDto(supplier));
    }
    public Optional<Supplier> findById(int id) {
        return dao.findById(id).map(this::fromDto);
    }

    public List<Supplier> findAll() {
        return dao.findAll().stream().map(this::fromDto).collect(Collectors.toList());
    }

    public void delete(int supplierId) {
        dao.delete(supplierId);
    }
    public void deleteProduct(int Productid){
        dao.deleteProduct(Productid);
    }

    public boolean addProdBySupplierID(int supplierId, int productId, double basePrice) {
        // קבלת מפה של productId -> basePrice עבור הספק
        Map<Integer, Double> products = dao.getProductPrices(supplierId);
        // אם המוצר כבר קיים במפה, לא מוסיפים שנית
        if (products.containsKey(productId)) {
            return false;
        }

        // מוסיפים את המוצר החדש עם המחיר לבסיס הטבלה דרך ה-DAO
        dao.addProductPrice(supplierId, productId, basePrice);
        return true;
    }

    public Set<DayOfWeek> findDeliveryDaysBySupplierId(int supplierId) {
        return dao.findById(supplierId)
                .map(SupplierDto::getSupplyDays)
                .orElse(Collections.emptySet());
    }

    public List<SupplierProductDiscount> findDiscountsForSupplierAndProduct(int supplierId, int productId) {
        return discountRepo.findDiscountsForSupplierAndProduct(supplierId, productId);
    }

    private SupplierDto toDto(Supplier supplier) {
        return new SupplierDto(
                supplier.getSupplierID(),
                supplier.getSupplierName(),
                supplier.gethasDeliveryService(),
                supplier.getSupplyDays(),
                supplier.productPricesByProdID,
                supplier.getDiscounts().stream()
                        .map(d -> new SupplierProductDiscountDto(
                                supplier.getSupplierID(),
                                d.getProductID(),
                                d.getMinQuantityForDiscount(),
                                d.getDiscountPercent()
                        ))
                        .collect(Collectors.toList()),
                supplier.getShipmentArea()

        );
    }

    private Supplier fromDto(SupplierDto dto) {
        Supplier s = new Supplier(dto.getSupplierId(), dto.getSupplierName(), dto.hasDeliveryService(),dto.getShipmentArea());

        s.getSupplyDays().addAll(dto.getSupplyDays());
        s.getProductPrices().putAll(dto.getProductPrices());
        for (SupplierProductDiscountDto discountDto : dto.getDiscounts()) {
            s.getDiscounts().add(discountRepo.fromDto(discountDto));
        }
        return s;
    }
}
