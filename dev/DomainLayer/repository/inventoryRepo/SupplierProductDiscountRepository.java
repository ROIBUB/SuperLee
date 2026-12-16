package DomainLayer.repository.inventoryRepo;

import DataLayer.dataAccess.SupplierProductDiscountDao;
import DomainLayer.inventoryDomain.supplier.SupplierProductDiscount;
import DTO.SupplierProductDiscountDto;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.stream.Collectors;

@Repository
public class SupplierProductDiscountRepository {
    private final SupplierProductDiscountDao dao;

    public SupplierProductDiscountRepository(SupplierProductDiscountDao dao) {
        this.dao = dao;
    }

    public void deleteProduct(int productID){
        dao.deleteProduct(productID);
    }
    public SupplierProductDiscount createSupplierDiscount(int supplierId, int productId, int minQuantity, double discountPercent){
        SupplierProductDiscount d = new SupplierProductDiscount(supplierId,productId,minQuantity,discountPercent);
        save(d);
        return d;
    }


    private SupplierProductDiscountDto toDto(SupplierProductDiscount discount) {
        return new SupplierProductDiscountDto(
                discount.getSupplierId(),
                discount.getProductID(),
                discount.getMinQuantityForDiscount(),
                discount.getDiscountPercent()
        );
    }

    public SupplierProductDiscount fromDto(SupplierProductDiscountDto dto) {
        return new SupplierProductDiscount(
                dto.getSupplierId(),
                dto.getProductId(),
                dto.getMinQuantityForDiscount(),
                dto.getDiscountPercent()
        );
    }

    public List<SupplierProductDiscount> findBySupplierId(int supplierId) {
        return dao.findBySupplierId(supplierId).stream()
                .map(this::fromDto)
                .collect(Collectors.toList());
    }

    public List<SupplierProductDiscountDto> findByProductId(int productId) {
        return dao.findByProductId(productId);
    }

    public void save(SupplierProductDiscount discount) {
        dao.save(toDto(discount));
    }

    public void delete(SupplierProductDiscount discount) {
        dao.delete(discount.getSupplierId(), discount.getProductID(), discount.getMinQuantityForDiscount());
    }

    public List<SupplierProductDiscount> findDiscountsForSupplierAndProduct(int supplierId, int productId) {
        List<SupplierProductDiscountDto> dtos = dao.findBySupplierAndProduct(supplierId, productId);
        return dtos.stream().map(this::fromDto).collect(Collectors.toList());
    }
}
