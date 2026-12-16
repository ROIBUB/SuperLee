package DataLayer.dataAccess;

import DTO.PriceHistoryDto;

import java.util.List;
import java.util.Optional;

public interface PriceHistoryDao {
    void save(PriceHistoryDto history);
    List<PriceHistoryDto> findByProductId(int productId);
    Optional<PriceHistoryDto> findLastByProductId(int productId);
    void deleteProduct(int productID);
}
