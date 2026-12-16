package DataLayer.dataAccess;

import DTO.DefectiveItemDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

@Repository
public class JdbcDefectiveItemDao implements DefectiveItemDao {
    private final JdbcTemplate jdbc;

    public JdbcDefectiveItemDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(DefectiveItemDto dto) {
        String sql = "INSERT INTO defective_items (item_id, product_id, defect_type, description, defect_date) VALUES (?, ?, ?, ?, ?)";
        jdbc.update(sql, dto.getItemId(), dto.getProductId(), dto.getDefectType(), dto.getDescription(), dto.getDefectDate());
    }

    @Override
    public List<DefectiveItemDto> findAll() {
        String sql = "SELECT * FROM defective_items";
        return jdbc.query(sql, this::mapRowToDto);
    }

    @Override
    public List<DefectiveItemDto> findByDateRange(LocalDate start, LocalDate end) {
        String sql = "SELECT * FROM defective_items WHERE defect_date BETWEEN ? AND ?";
        return jdbc.query(sql, this::mapRowToDto, start, end);
    }

    private DefectiveItemDto mapRowToDto(ResultSet rs, int rowNum) throws SQLException {
        return new DefectiveItemDto(
                rs.getInt("item_id"),
                rs.getInt("product_id"),
                rs.getString("defect_type"),
                rs.getString("description"),
                rs.getDate("defect_date").toLocalDate()
        );
    }
}
