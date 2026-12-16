package DataLayer.dataAccess;

import DTO.SaleOrderDto;
import java.time.LocalDate;
import java.util.List;

public interface SaleOrderDao {
    void save(SaleOrderDto dto);
    SaleOrderDto find(int orderId);
    List<SaleOrderDto> findAll();
    void delete(int orderId);
    List<SaleOrderDto> findByDateRange(LocalDate from, LocalDate to);
    List<SaleOrderDto> findByProductId(int productId);
    SaleOrderDto findLastOrder();
    int getTotalProductSalesInDateRange(int productId, LocalDate from, LocalDate to);
    void update(SaleOrderDto dto);
    }
