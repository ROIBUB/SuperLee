package DomainLayer;



import DataLayer.DatabaseConnector;
import DataLayer.JdbcDeliveryRequestDao;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.SQLException;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;


public class DataBaseTest {

    private DeliveryRepository deliveryRepo;
    private DeliveryRequestRepository deliveryRequestRepository;
    private static JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setup() {
        deliveryRepo = new DeliveryRepository();
        DatabaseConnector.initialize("config.properties");
        jdbcTemplate = new JdbcTemplate(DatabaseConnector.getDataSource());
        this.deliveryRequestRepository = new DeliveryRequestRepository(new JdbcDeliveryRequestDao(jdbcTemplate));
    }


    @Test
    public void getTodayOrdersTest() {
        deliveryRequestRepository.getTodayOrders();
        int size = deliveryRequestRepository.getTodayOrders().size();
        assertTrue(size > 0);
    }

    @Test
    public void getDriversInShift() throws Exception {
        List<String> drivers = deliveryRepo.getAvailableDriversOrLoad(0, 8);
        for (String driver : drivers) {
            System.out.println(driver);
        }
        int size = drivers.size();
        assertTrue(size > 0);
    }
}


