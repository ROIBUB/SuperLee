package DataLayer.dataAccess;

import DTO.PeriodicOrderDto;
import java.time.DayOfWeek;
import java.util.List;

public interface PeriodicOrderDao {
    void save(PeriodicOrderDto dto);
    PeriodicOrderDto find(int id);
    List<PeriodicOrderDto> findAll();
    void delete(int id);
    void update(PeriodicOrderDto dto);
    List<PeriodicOrderDto> findByDay(DayOfWeek day);
}
