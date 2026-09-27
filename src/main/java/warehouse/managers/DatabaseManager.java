package warehouse.managers;

import java.sql.*;

public class DatabaseManager {
    private static final String PROD_URL = "jdbc:postgresql://localhost:5432/warehouse_db";
    private static final String TEST_URL = "jdbc:postgresql://localhost:5432/warehouse_test_db";

    private static final String USER = "postgres";
    private static final String PASSWORD = "Java123";

    public static Connection connect() {
        try {
            boolean isTestMode = Boolean.parseBoolean(System.getProperty("test.mode", "false"));

            String activeUrl = isTestMode ? TEST_URL : PROD_URL;

            if (isTestMode) {
                System.out.println("[DB Manager] -> CONNECTED TO TEST SANDBOX");
            } else {
                System.out.println("[DB Manager] -> WARNING: CONNECTED TO PRODUCTION DATABASE");
            }

            return DriverManager.getConnection(activeUrl, USER, PASSWORD);
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }
}