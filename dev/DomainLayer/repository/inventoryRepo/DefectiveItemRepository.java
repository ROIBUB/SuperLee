package DomainLayer.repository.inventoryRepo;

import DataLayer.dataAccess.DefectiveItemDao;
import DTO.DefectiveItemDto;
import DomainLayer.inventoryDomain.inventory.DefectiveItem;

import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Repository
public class DefectiveItemRepository {
    private final DefectiveItemDao dao;
    private static final AtomicInteger nextId = new AtomicInteger(1);


    public DefectiveItemRepository(DefectiveItemDao dao) {
        this.dao = dao;
    }

    public void save(DefectiveItem item) {
        DefectiveItemDto dto = toDto(item);
        dao.save(dto);
        item.setItemId(dto.getItemId());
    }

    public List<DefectiveItem> findAll() {
        return dao.findAll().stream().map(this::fromDto).collect(Collectors.toList());
    }

    public List<DefectiveItem> findByDateRange(LocalDate start, LocalDate end) {
        return dao.findByDateRange(start, end).stream().map(this::fromDto).collect(Collectors.toList());
    }

    private DefectiveItemDto toDto(DefectiveItem item) {
        return new DefectiveItemDto(
                item.getItemId(),
                item.getProductId(),
                item.getDefectType(),
                item.getDescription(),
                item.getDefectDate()
        );
    }

    private DefectiveItem fromDto(DefectiveItemDto dto) {
        return new DefectiveItem(
                dto.getItemId(),
                dto.getProductId(),
                dto.getDefectType(),
                dto.getDescription(),
                dto.getDefectDate()
        );
    }

}
