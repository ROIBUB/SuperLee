package DataLayer.dataAccess;

import DTO.SupplierProductDiscountDto;
import java.util.List;

public interface SupplierProductDiscountDao {
    List<SupplierProductDiscountDto> findBySupplierId(int supplierId);
    List<SupplierProductDiscountDto> findByProductId(int productId);
    List<SupplierProductDiscountDto> findBySupplierAndProduct(int supplierId, int productId);
    void save(SupplierProductDiscountDto dto);
    void delete(int supplierId, int productId, int minQuantity);
    void deleteProduct(int productID);
    }
