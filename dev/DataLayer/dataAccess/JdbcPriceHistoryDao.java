package DataLayer.dataAccess;

import DTO.PriceHistoryDto;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
@Repository
public class JdbcPriceHistoryDao implements PriceHistoryDao {

    private final JdbcTemplate jdbc;

    public JdbcPriceHistoryDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(PriceHistoryDto dto) {
        String sql = "INSERT INTO price_history (product_id, price, start_date) VALUES (?, ?, ?)";
        jdbc.update(sql,
                dto.getProductId(),
                dto.getPrice(),
                dto.getStartDate()
        );
    }

    @Override
    public List<PriceHistoryDto> findByProductId(int productId) {
        String sql = "SELECT product_id AS productId, price, start_date AS startDate " +
                "FROM price_history WHERE product_id = ? ORDER BY start_date ASC, id ASC";

        return jdbc.query(
                sql,
                new BeanPropertyRowMapper<>(PriceHistoryDto.class),
                productId
        );
    }

    @Override
    public Optional<PriceHistoryDto> findLastByProductId(int productId) {
        String sql = "SELECT product_id AS productId, price, start_date AS startDate " +
                "FROM price_history WHERE product_id = ? AND start_date <= CURRENT_DATE ORDER BY start_date DESC, id DESC LIMIT 1";

        List<PriceHistoryDto> result = jdbc.query(
                sql,
                new BeanPropertyRowMapper<>(PriceHistoryDto.class),
                productId
        );

        return result.stream().findFirst();
    }
    public void deleteProduct(int productID){
        String sqlHist = "DELETE FROM price_history WHERE product_id = ?";
        jdbc.update(sqlHist, productID);
    }
}
