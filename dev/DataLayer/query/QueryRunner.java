package DataLayer.query;

import DomainLayer.BusinessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Runs the read-only queries of the API. The result columns are the fields of the view records. */
@Component
public class QueryRunner {
    private final JdbcClient jdbc;

    public QueryRunner(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Builds a parameter map that allows null values: params("a", 1, "b", null). */
    public static Map<String, Object> params(Object... namesAndValues) {
        Map<String, Object> params = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            params.put((String) namesAndValues[i], namesAndValues[i + 1]);
        }
        return params;
    }

    /** The search text as a LIKE pattern. Wildcards typed by the user are ordinary characters. */
    public static String pattern(String search) {
        if (search == null || search.isBlank()) return null;
        return "%" + search.strip().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    public <T> List<T> list(String sql, Map<String, ?> params, Class<T> type) {
        return jdbc.sql(sql).params(params).query(type).list();
    }

    public <T> T one(String sql, Map<String, ?> params, Class<T> type) {
        return jdbc.sql(sql).params(params).query(type).single();
    }

    /**
     * Returns one page of the query. Only fields of the view record can be sorted,
     * so the sort parameter cannot carry SQL.
     */
    public <T> Page<T> page(String sql, Map<String, ?> params, PageRequest request, String defaultSort, Class<T> type) {
        String sort = request.sort() == null ? defaultSort : request.sort();
        String field = sort.split(",")[0];
        if (Arrays.stream(type.getRecordComponents()).noneMatch(component -> component.getName().equals(field))) {
            throw BusinessException.rule("The list cannot be sorted by " + field);
        }
        String key = column(type.getRecordComponents()[0].getName());
        String order = " ORDER BY " + column(field) + (sort.endsWith(",desc") ? " DESC" : " ASC") + " NULLS LAST, " + key;
        Map<String, Object> all = new LinkedHashMap<>(params);
        long total = jdbc.sql("SELECT COUNT(*) FROM (" + sql + ") t").params(all).query(Long.class).single();
        all.put("limit", request.size());
        all.put("offset", (long) request.page() * request.size());
        List<T> items = jdbc.sql("SELECT * FROM (" + sql + ") t" + order + " LIMIT :limit OFFSET :offset").params(all).query(type).list();
        return new Page<>(items, request.page(), request.size(), total);
    }

    private static String column(String field) {
        return field.replaceAll("([A-Z])", "_$1").toLowerCase();
    }

    public List<Integer> branchIds() {
        return jdbc.sql("SELECT branch_id FROM employees.branches ORDER BY branch_id").query(Integer.class).list();
    }

    /** The same table of every branch, with the branch number as an additional column. */
    public String allBranches(String table, String columns) {
        return branchIds().stream().map(id -> "SELECT " + id + " AS branch_id, " + columns + " FROM branch_" + id + "." + table)
                .collect(Collectors.joining(" UNION ALL ", "(", ")"));
    }
}
