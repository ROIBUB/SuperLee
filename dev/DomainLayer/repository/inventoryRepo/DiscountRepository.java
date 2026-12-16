package DomainLayer.repository.inventoryRepo;

import DataLayer.dataAccess.DiscountDao;
import DTO.DiscountDto;
import DomainLayer.inventoryDomain.discount.Discount;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.stream.Collectors;

@Repository
public class DiscountRepository {
    private final DiscountDao dao;

    public DiscountRepository(DiscountDao dao) {
        this.dao = dao;
    }

    public void save(Discount discount) {
        DiscountDto dto = toDto(discount);
        dao.save(dto);
        discount.setDiscountId(dto.getDiscountId()); // Update domain object with generated ID
    }

    public void delete(int id) {
        dao.delete(id);
    }

    public Discount find(int id) {
        DiscountDto dto = dao.find(id);
        return dto != null ? fromDto(dto) : null;
    }

    public List<Discount> findAll() {
        return dao.findAll().stream()
                .map(this::fromDto)
                .collect(Collectors.toList());
    }


    public List<Discount> findActive() {
        return findAll().stream()
                .filter(Discount::isActivated)
                .collect(Collectors.toList());
    }

    public void updateDiscount(Discount d) {
        dao.update(toDto(d));
    }

    private Discount fromDto(DiscountDto dto) {
        return new Discount(
                dto.getDiscountId(),
                dto.getStartDate(),
                dto.getEndDate(),
                dto.getPercent(),
                dto.getTargetid(),
                dto.getTargetType(),
                dto.isActivated()
        );
    }

    private DiscountDto toDto(Discount discount) {
        return new DiscountDto(
                discount.getDiscountId(),
                discount.getTargetType(),
                discount.getTargetId(),
                discount.getPercentage(),
                discount.getStartDate(),
                discount.getEndDate(),
                discount.isActivated()
        );
    }
}
