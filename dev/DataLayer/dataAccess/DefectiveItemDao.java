package DataLayer.dataAccess;


import DTO.DefectiveItemDto;

import java.time.LocalDate;
import java.util.List;

public interface DefectiveItemDao {
    void save(DefectiveItemDto dto);
    List<DefectiveItemDto> findAll();
    List<DefectiveItemDto> findByDateRange(LocalDate start, LocalDate end);
}
