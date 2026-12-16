package DomainLayer;

import DomainLayer.repository.DeliveryRepository;
import DomainLayer.repository.DeliveryRequestRepository;
import DataLayer.JdbcDeliveryRequestDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import support.DatabaseExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(DatabaseExtension.class)
public class DataBaseTest {

    private DeliveryRepository deliveryRepo;
    private DeliveryRequestRepository deliveryRequestRepository;

    @BeforeEach
    void setup() {
        deliveryRepo = new DeliveryRepository();
        deliveryRequestRepository = new DeliveryRequestRepository(new JdbcDeliveryRequestDao(DatabaseExtension.jdbc()));
    }

    @Test
    public void getTodayOrdersTest() {
        assertTrue(deliveryRequestRepository.getTodayOrders().size() > 0);
    }

    @Test
    public void getDriversInShift() throws Exception {
        // The original test used shift 8, which only matched when it ran on a Thursday morning
        int todayMorningShift = LocalDate.now().getDayOfWeek().getValue() % 7 * 2;
        List<String> drivers = deliveryRepo.getAvailableDriversOrLoad(0, todayMorningShift);
        assertTrue(drivers.size() > 0);
    }
}
