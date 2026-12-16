package DataLayer.dataAccess;
import DTO.PeriodicOrderDto;
import DTO.SupplyOrderDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.sql.Date;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Repository
public class JdbcPeriodicOrderDao implements PeriodicOrderDao {
    private final JdbcTemplate jdbc;
    private final SupplyOrderDao supplyOrderDao;

    public JdbcPeriodicOrderDao(JdbcTemplate jdbc, SupplyOrderDao supplyOrderDao) {
        this.jdbc = jdbc;
        this.supplyOrderDao = supplyOrderDao;
    }

    @Override
    public void save(PeriodicOrderDto dto) {
        String daysStr = dto.getSupplyDays().stream()
                .map(DayOfWeek::name)
                .collect(Collectors.joining(","));

        String sql = "INSERT INTO periodic_orders (supplier_id, supply_days, last_supplied, has_delivery, template_order_id) " +
                "VALUES (?, ?, ?, ?, ?)";

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, dto.getTemplateOrder().getSupplierId());
            ps.setString(2, daysStr);
            if (dto.getLastSupplied() != null) {
                ps.setDate(3, Date.valueOf(dto.getLastSupplied()));
            } else {
                ps.setNull(3, Types.DATE);
            }
            ps.setBoolean(4, dto.isHasDelivery());
            ps.setInt(5, dto.getTemplateOrder().getOrderID());
            return ps;
        }, keyHolder);

        Map<String, Object> keys = keyHolder.getKeys();
        if (keys != null && keys.containsKey("id")) {
            dto.setPeriodicId(((Number) keys.get("id")).intValue());
        }
    }


    @Override
    public PeriodicOrderDto find(int id) {
        String sql = "SELECT * FROM periodic_orders WHERE id = ?";
        return jdbc.queryForObject(sql, new Object[]{id}, this::mapRowToDto);
    }

    @Override
    public List<PeriodicOrderDto> findAll() {
        return jdbc.query("SELECT * FROM periodic_orders", this::mapRowToDto);
    }

    @Override
    public List<PeriodicOrderDto> findByDay(DayOfWeek day) {
        String sql = "SELECT * FROM periodic_orders WHERE supply_days LIKE ?";
        String pattern = "%" + day.name() + "%";
        return jdbc.query(sql, this::mapRowToDto, pattern);
    }

    @Override
    public void delete(int orderId) {
        jdbc.update("DELETE FROM periodic_order_lines WHERE order_id = ?", orderId);
        jdbc.update("DELETE FROM periodic_orders WHERE id = ?", orderId);
    }

    @Override
    public void update(PeriodicOrderDto dto) {
        String daysStr = dto.getSupplyDays().stream()
                .map(DayOfWeek::name)
                .collect(Collectors.joining(","));

        String sql1 = "UPDATE periodic_orders " +
                "SET supplier_id = ?, supply_days = ?, last_supplied = ?, has_delivery = ?, template_order_id = ? " +
                "WHERE id = ?";

        jdbc.update(sql1,
                dto.getTemplateOrder().getSupplierId(),
                daysStr,
                dto.getLastSupplied() != null ? Date.valueOf(dto.getLastSupplied()) : null,
                dto.isHasDelivery(),
                dto.getTemplateOrder().getOrderID(),
                dto.getPeriodicId()
        );

        String sql2 = "UPDATE supply_orders SET order_status = ? WHERE order_id = ?";
        jdbc.update(sql2,
                dto.getTemplateOrder().getStatus().name(),
                dto.getTemplateOrder().getOrderID()
        );
    }


    private PeriodicOrderDto mapRowToDto(ResultSet rs, int rowNum) throws SQLException {
        int periodicId = rs.getInt("id");

        String[] daysArray = rs.getString("supply_days").split(",");
        Set<DayOfWeek> supplyDays = Arrays.stream(daysArray)
                .map(String::trim)
                .map(DayOfWeek::valueOf)
                .collect(Collectors.toSet());

        LocalDate lastSupplied = null;
        Date sqlLast = rs.getDate("last_supplied");
        if (sqlLast != null) {
            lastSupplied = sqlLast.toLocalDate();
        }

        boolean hasDelivery = rs.getBoolean("has_delivery");

        int templateOrderId = rs.getInt("template_order_id");

        Optional<SupplyOrderDto> optTemplate = supplyOrderDao.find(templateOrderId);
        SupplyOrderDto templateOrder = optTemplate.orElse(null);

        return new PeriodicOrderDto(periodicId,
                templateOrder,
                supplyDays,
                lastSupplied,
                hasDelivery);
    }

}
