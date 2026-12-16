package DataLayer.dataAccess;

import DTO.DiscountDto;

import DomainLayer.inventoryDomain.discount.DiscountTargetType;

import java.time.LocalDate;
import java.util.List;

public interface DiscountDao {
    void save(DiscountDto dto);
    void delete(int id);
    DiscountDto find(int id);
    List<DiscountDto> findAll();
    void update(DiscountDto dto);
}
