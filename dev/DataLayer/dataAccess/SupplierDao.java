package DataLayer.dataAccess;

import DTO.SupplierDto;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface SupplierDao {
    void save(SupplierDto supplier);
    Optional<SupplierDto> findById(int supplierId);
    List<SupplierDto> findAll();
    void delete(int supplierId);
    void deleteProduct(int Productid);
    void update(SupplierDto supplier);
    void addProductPrice(int supplierId, int productId, double basePrice);
    Map<Integer, Double> getProductPrices(int supplierId);


}
