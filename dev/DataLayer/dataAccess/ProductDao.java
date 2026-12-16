package DataLayer.dataAccess;

import DTO.ProductDto;

import java.util.List;
import java.util.Optional;

public interface ProductDao {

    List<ProductDto> findAll();
    Optional<ProductDto> findById(int id);
    Optional<ProductDto> findByName(String productName);
    List<ProductDto> findByleafCategoryID(int categoryId);
    void save(ProductDto dto);
    void update(ProductDto dto);
    void delete(int id);
    /** Locks the product until the transaction ends, so its stock counters are changed one at a time. */
    void lock(int id);
}
