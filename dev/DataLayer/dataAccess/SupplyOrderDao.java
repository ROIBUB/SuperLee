package DataLayer.dataAccess;
import DTO.SupplyOrderDto;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SupplyOrderDao {
    void save(SupplyOrderDto dto);
    Optional<SupplyOrderDto> find(int orderId);
    List<SupplyOrderDto> findAll();
    void delete(int orderId);
    void updateStatus(int orderId, String status);
    /** Returns false if the order was not waiting to be received. */
    boolean markAsReceived(int orderId, LocalDate arrivalDate);

    List<SupplyOrderDto> findOrdersByProductId(int productId);
    List<SupplyOrderDto> findByDateRange(LocalDate start, LocalDate end);
    List<SupplyOrderDto> findBySupplierId(int supplierId);
    List<SupplyOrderDto> findByStatusAndType(String status, String type);
    List<SupplyOrderDto> findBySupplierTypeStatus(int supplierId, String type, String status);
}
