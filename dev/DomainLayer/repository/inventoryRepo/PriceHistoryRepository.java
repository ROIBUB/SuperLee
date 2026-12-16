package DomainLayer.repository.inventoryRepo;

import DataLayer.dataAccess.PriceHistoryDao;
import DomainLayer.inventoryDomain.inventory.PriceHistory;
import DTO.PriceHistoryDto;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class PriceHistoryRepository {

    private final PriceHistoryDao dao;

    public PriceHistoryRepository(PriceHistoryDao dao) {
        this.dao = dao;
    }

    public void save(PriceHistory history) {
        dao.save(toDto(history));
    }

    public List<PriceHistory> findByProductId(int productId) {
        return dao.findByProductId(productId).stream()
                .map(this::fromDto)
                .collect(Collectors.toList());
    }


    public Optional<PriceHistory> findLastByProductId(int productId) {
        return dao.findLastByProductId(productId)
                .map(this::fromDto);
    }


    public double getLastRecordedPrice(int productId) {
        return dao.findLastByProductId(productId)
                .map(PriceHistoryDto::getPrice)
                .orElse(-1.0);
    }
    public void deleteProduct(int productID){
        dao.deleteProduct(productID);
    }


    private PriceHistoryDto toDto(PriceHistory history) {
        return new PriceHistoryDto(
                history.productId(),
                history.price(),
                history.startDate()
        );
    }

    private PriceHistory fromDto(PriceHistoryDto dto) {
        return new PriceHistory(
                dto.getProductId(),
                dto.getPrice(),
                dto.getStartDate()
        );
    }
}

