package warehouse.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
public class StorageLocationDAO {

    private final JdbcTemplate jdbcTemplate;

    public StorageLocationDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // CRUD

    // Add
    public void addLocations() {
        String sql = """
                INSERT INTO storage_location (locationid, aisle, shelf, bin, capacity)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT (locationid) DO NOTHING
                """;

        List<Object[]> batchArgs = new ArrayList<>();
        for (int aisle = 1; aisle <= 6; aisle++) {
            for (char shelf = 'A'; shelf <= 'G'; shelf++) {
                for (int bin = 1; bin <= 10; bin++) {
                    String locationId = aisle + "-" + shelf + "-" + bin;
                    int capacity = 100;
                    batchArgs.add(new Object[]{locationId, aisle, String.valueOf(shelf), bin, capacity});
                }
            }
        }

        jdbcTemplate.batchUpdate(sql, batchArgs);
    }

    // Read all
    public List<String> viewAllLocationIDs() {
        String sql = "SELECT locationid FROM storage_location ORDER BY locationid";
        return jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString("locationid"));
    }
}