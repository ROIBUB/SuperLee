package DomainLayer;

import support.DatabaseTest;
import org.springframework.beans.factory.annotation.Autowired;

import DomainLayer.repository.DeliveryRepository;
import DomainLayer.repository.DeliveryRequestRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DatabaseTest
public class DataBaseTest {

    @Autowired
    private DeliveryRepository deliveryRepo;
    @Autowired
    private DeliveryRequestRepository deliveryRequestRepository;

    @Test
    public void getTodayOrdersTest() {
        assertTrue(deliveryRequestRepository.getTodayOrders().size() > 0);
    }

    @Test
    public void getDriversInShift() throws Exception {
        // The original test used shift 8, which only matched when it ran on a Thursday morning
        int todayMorningShift = LocalDate.now().getDayOfWeek().getValue() % 7 * 2;
        List<String> drivers = deliveryRepo.getAvailableDrivers(0, Shift.currentWeekStart(), todayMorningShift);
        assertTrue(drivers.size() > 0);
    }
}
