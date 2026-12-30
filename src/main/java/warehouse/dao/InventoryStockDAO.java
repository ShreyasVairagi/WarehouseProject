package warehouse.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import warehouse.exceptions.StockCapacityException;
import warehouse.model.InventoryStock;
import warehouse.model.Product;
import warehouse.model.StorageLocation;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class InventoryStockDAO {

    private final JdbcTemplate jdbcTemplate;

    public InventoryStockDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private InventoryStock mapStockRow(ResultSet rs, Product product) throws SQLException {
        StorageLocation location = new StorageLocation(
                rs.getString("locationid"),
                rs.getInt("aisle"),
                rs.getString("shelf").charAt(0),
                rs.getInt("bin"),
                rs.getInt("capacity")
        );

        return new InventoryStock(product, location, rs.getInt("quantity"));
    }

    private InventoryStock mapStockRow(ResultSet rs, Product product, StorageLocation location) throws SQLException {
        return new InventoryStock(product, location, rs.getInt("quantity"));
    }

    public List<InventoryStock> viewAllStock() {
        String sql = "SELECT pl.product_id, pl.locationid, pl.quantity, " +
                "s.aisle, s.shelf, s.bin, s.capacity " +
                "FROM product_location pl " +
                "JOIN storage_location s ON pl.locationid = s.locationid";

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Product product = new Product(rs.getInt("product_id"));
            return mapStockRow(rs, product);
        });
    }

    public List<InventoryStock> findStockForProduct(Product product) {
        String sql = "SELECT pl.locationid, pl.quantity, s.aisle, s.shelf, s.bin, s.capacity " +
                "FROM product_location pl " +
                "JOIN storage_location s ON pl.locationid = s.locationid " +
                "WHERE pl.product_id = ?";

        return jdbcTemplate.query(sql, (rs, rowNum) -> mapStockRow(rs, product), product.getId());
    }

    public Map<Integer, List<InventoryStock>> findAllStockGroupedByProductId() {
        String sql = """
            SELECT product_id, locationid, quantity
            FROM product_location
            ORDER BY product_id, locationid
            """;

        Map<Integer, List<InventoryStock>> stockByProductId = new LinkedHashMap<>();

        jdbcTemplate.query(sql, rs -> {
            int productId = rs.getInt("product_id");
            String locationId = rs.getString("locationid");
            int quantity = rs.getInt("quantity");

            StorageLocation location = new StorageLocation(locationId, 0, ' ', 0, 0);
            InventoryStock stock = new InventoryStock(
                    new Product(productId),
                    location,
                    quantity
            );

            stockByProductId
                    .computeIfAbsent(productId, k -> new ArrayList<>())
                    .add(stock);
        });

        return stockByProductId;
    }


    public List<InventoryStock> stockAtLocation(StorageLocation storageLocation) {
        String sql = "SELECT pl.product_id, pl.locationid, pl.quantity " +
                "FROM product_location pl " +
                "WHERE pl.locationid = ?";

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Product product = new Product(rs.getInt("product_id"));
            return mapStockRow(rs, product, storageLocation);
        }, storageLocation.getLocationID());
    }

    public boolean addProductToLocation(int productId, String locationId, int quantity) {
        List<Integer> existingProductIds = jdbcTemplate.query(
                """
                SELECT product_id
                FROM product_location
                WHERE locationid = ?
                FOR UPDATE
                """,
                (rs, rowNum) -> rs.getInt("product_id"),
                locationId
        );

        if (!existingProductIds.isEmpty()) {
            int existingProductId = existingProductIds.get(0);
            if (existingProductId != productId) {
                throw new StockCapacityException(
                        "Location " + locationId + " already holds product " + existingProductId + "."
                );
            }

            int updated = jdbcTemplate.update(
                    """
                    UPDATE product_location
                    SET quantity = quantity + ?
                    WHERE locationid = ? AND product_id = ?
                    """,
                    quantity,
                    locationId,
                    productId
            );
            return updated > 0;
        }

        int inserted = jdbcTemplate.update(
                """
                INSERT INTO product_location (product_id, locationid, quantity)
                VALUES (?, ?, ?)
                """,
                productId,
                locationId,
                quantity
        );
        return inserted > 0;
    }

    public boolean updateQuantity(int productId, String locationId, int quantityChange) {
        String sql = """
            UPDATE product_location
            SET quantity = quantity + ?
            WHERE product_id = ? AND locationid = ?
            """;

        return jdbcTemplate.update(sql, quantityChange, productId, locationId) > 0;
    }

    public double getTotalInventoryValue() {
        String sql = """
            SELECT COALESCE(SUM(pl.quantity * p.buyprice), 0)
            FROM product_location pl
            JOIN product p ON pl.product_id = p.productid
            """;

        Double total = jdbcTemplate.queryForObject(sql, Double.class);
        return total != null ? total : 0.0;
    }

    public boolean removeLocation(int productId, String locationId) {
        String sql = "DELETE FROM product_location WHERE product_id = ? AND locationid = ?";
        return jdbcTemplate.update(sql, productId, locationId) > 0;
    }

    public void removeLocation(int productId) {
        String sql = "DELETE FROM product_location WHERE product_id = ?";
        jdbcTemplate.update(sql, productId);
    }

    public boolean locationExists(String locationId) {
        String sql = "SELECT EXISTS(SELECT 1 FROM storage_location WHERE locationid = ?)";

        Boolean exists = jdbcTemplate.queryForObject(sql, Boolean.class, locationId);
        return Boolean.TRUE.equals(exists);
    }

    public int getQuantityForProductAndLocation(int productId, String locationId) {
        String sql = "SELECT quantity FROM product_location WHERE product_id = ? AND locationid = ?";

        List<Integer> quantities = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> rs.getInt("quantity"),
                productId,
                locationId
        );
        return quantities.isEmpty() ? 0 : quantities.get(0);
    }

    public int getTotalStockAtLocation(String locationId) {
        String sql = "SELECT COALESCE(SUM(quantity), 0) FROM product_location WHERE locationid = ?";

        Integer total = jdbcTemplate.queryForObject(sql, Integer.class, locationId);
        return total != null ? total : 0;
    }

    public int getLocationCapacity(String locationId) {
        String sql = "SELECT capacity FROM storage_location WHERE locationid = ?";

        List<Integer> capacities = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> rs.getInt("capacity"),
                locationId
        );
        return capacities.isEmpty() ? 0 : capacities.get(0);
    }

    public boolean hasNonZeroStockForProduct(int productId) {
        String sql = "SELECT EXISTS (" +
                "SELECT 1 FROM product_location " +
                "WHERE product_id = ? AND quantity <> 0" +
                ")";

        Boolean exists = jdbcTemplate.queryForObject(sql, Boolean.class, productId);
        return Boolean.TRUE.equals(exists);
    }

    public Integer findProductIdAtLocation(String locationId) {
        String sql = "SELECT product_id FROM product_location WHERE locationid = ?";
        List<Integer> ids = jdbcTemplate.query(sql, (rs, rowNum) -> rs.getInt("product_id"), locationId);
        return ids.isEmpty() ? null : ids.get(0);
    }


}
