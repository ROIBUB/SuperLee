package DomainLayer.repository;

import DataLayer.EstimateWeeklyWeightDao;
import DTO.EstimateWeeklyWeightDto;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.util.List;

@Repository
public class EstimateWeeklyWeightRepository {
    private final EstimateWeeklyWeightDao estimateDao;

    public EstimateWeeklyWeightRepository(EstimateWeeklyWeightDao Dao){
        this.estimateDao = Dao;
    }
    public EstimateWeeklyWeightDto findByBranchIdAndDay(int branchId, DayOfWeek day) {
        return estimateDao.findByBranchAndDay(branchId, day.toString());
    }

    public void update(EstimateWeeklyWeightDto dto) {
        estimateDao.update(dto);

    }
    public void save(EstimateWeeklyWeightDto dto) {
        estimateDao.save(dto);
    }

    public void saveInitialDaysForNewBranch(int branchId) {
        for (DayOfWeek day : DayOfWeek.values()) {
            EstimateWeeklyWeightDto dto = new EstimateWeeklyWeightDto(branchId, day.toString(), 0);
            estimateDao.save(dto);
        }
    }
    public void delete(int branchId, DayOfWeek day) {
        EstimateWeeklyWeightDto dto = estimateDao.findByBranchAndDay(branchId, day.toString());
        if (dto != null) {
            estimateDao.delete(dto);
        }
    }

    public List<EstimateWeeklyWeightDto> findAll() {
        return estimateDao.findAll();
    }

}
