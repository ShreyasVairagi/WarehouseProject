package warehouse.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import warehouse.model.*;

import java.util.List;

import org.springframework.stereotype.Repository;

@Repository
public class ProductDAO {

    private final JdbcTemplate jdbcTemplate;

    public ProductDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    //CRUD

    //add
    public int addProduct(Product product) {
        String sql = "INSERT INTO product (name, description, buyprice, sellprice, minimumstock, supplierid) " +
                "VALUES (?, ?, ?, ?, ?, ?) RETURNING productid";

        return jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                product.getName(),
                product.getDescription(),
                product.getBuyPrice(),
                product.getSellPrice(),
                product.getMinimumStock(),
                product.getSupplier().getId()
        );
    }

    private static final RowMapper<Product> PRODUCT_ROW_MAPPER = (rs, rowNum) -> {
        int supplierId = rs.getInt("supplierid");
        String supplierName = rs.getString("supplier_name");
        Supplier supplier = (supplierName != null)
                ? new Supplier(supplierId, supplierName, null, null, null)
                : new Supplier(supplierId);

        return new Product(
                rs.getInt("productid"),
                rs.getString("name"),
                rs.getString("description"),
                rs.getDouble("buyprice"),
                rs.getDouble("sellprice"),
                rs.getInt("minimumstock"),
                supplier
        );
    };

    private static final String PRODUCT_WITH_SUPPLIER_SELECT = """
            SELECT p.productid, p.name, p.description, p.buyprice, p.sellprice,
                   p.minimumstock, p.supplierid, s.name AS supplier_name
            FROM product p
            LEFT JOIN supplier s ON p.supplierid = s.supplierid
            """;

    public List<Product> viewAllProducts() {
        return jdbcTemplate.query(PRODUCT_WITH_SUPPLIER_SELECT, PRODUCT_ROW_MAPPER);
    }

    public Product findSingleProduct(int id) {
        String sql = PRODUCT_WITH_SUPPLIER_SELECT + " WHERE p.productid = ?";
        List<Product> results = jdbcTemplate.query(sql, PRODUCT_ROW_MAPPER, id);
        return results.isEmpty() ? null : results.get(0);
    }

    // update
    public int updateProduct(Product product) {
        String sql = "UPDATE product SET name = ?, description = ?, buyprice = ?, sellprice = ?, minimumstock = ?, supplierid = ? WHERE productid = ? RETURNING productid";

        return jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                product.getName(),
                product.getDescription(),
                product.getBuyPrice(),
                product.getSellPrice(),
                product.getMinimumStock(),
                product.getSupplier().getId(),
                product.getId()
        );
    }

    //delete
    public boolean deleteProduct(int productId) {
        String sql = "DELETE FROM product WHERE productid = ?";
        return jdbcTemplate.update(sql, productId) > 0;
    }

    public int countBySupplierId(int supplierId) {
        String sql = "SELECT COUNT(*) FROM product WHERE supplierid = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, supplierId);
        return count != null ? count : 0;
    }
}
