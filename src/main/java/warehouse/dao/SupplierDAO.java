package warehouse.dao;

import org.springframework.stereotype.Repository;
import warehouse.managers.DatabaseManager;
import warehouse.model.Supplier;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class SupplierDAO {
    //CRUD

    // Add Supplier
    public boolean add(Supplier supplier){
        String query = "INSERT INTO Supplier (name, phone, email, address) VALUES (?,?,?,?);";
        try(Connection con = DatabaseManager.connect();
        PreparedStatement pstmt = con.prepareStatement(query)){

            pstmt.setString(1, supplier.getName());
            pstmt.setString(2, supplier.getPhone());
            pstmt.setString(3, supplier.getEmail());
            pstmt.setString(4, supplier.getAddress());

            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Read Supplier data
    public List<Supplier> viewAll(){
        List<Supplier> suppliers = new ArrayList<>();
        String query = "SELECT * FROM Supplier";
        try(Connection con = DatabaseManager.connect();
            PreparedStatement pstmt = con.prepareStatement(query);
            ResultSet rs = pstmt.executeQuery()){

            while (rs.next()) {
                Supplier supplier = new Supplier(rs.getString("name"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        rs.getString("address"));

                suppliers.add(supplier);
            }
        }catch (SQLException e){
            e.printStackTrace();
        }
        return suppliers;
    }

    //Update Info
    public boolean update(Supplier supplier){
        String query = "UPDATE Supplier SET name = ?, phone = ?, email = ?, address = ? WHERE supplierid = ?;";

        try(Connection con = DatabaseManager.connect();
            PreparedStatement pstmt = con.prepareStatement(query)){
            pstmt.setString(1, supplier.getName());
            pstmt.setString(2, supplier.getPhone());
            pstmt.setString(3, supplier.getEmail());
            pstmt.setString(4, supplier.getAddress());
            pstmt.setInt(5, supplier.getId());

            return pstmt.executeUpdate() > 0;
        }catch (SQLException e){
            e.printStackTrace();
            return false;
        }
    }

    public boolean delete(int id){
        String query = "DELETE FROM Supplier WHERE supplierid = ? ";
        try(Connection con = DatabaseManager.connect();
            PreparedStatement pstmt = con.prepareStatement(query)){
                pstmt.setInt(1, id);
                return pstmt.executeUpdate() > 0;
        }catch (SQLException e){
            e.printStackTrace();
            return false;
        }
    }

    public Supplier findSingleSupplier(int id){
        String query = "SELECT * FROM Supplier WHERE supplierid = ?";
        Supplier supplierObj = null;

        try(Connection con = DatabaseManager.connect();
            PreparedStatement pstmt = con.prepareStatement(query)){
            pstmt.setInt(1, id);
            try(ResultSet rs = pstmt.executeQuery()){
                if (rs.next()){
                    int supplierId = rs.getInt("supplierid");
                    String name = rs.getString("name");
                    String phone = rs.getString("phone");
                    String email = rs.getString("email");
                    String address = rs.getString("address");
                    supplierObj = new Supplier(supplierId, name, email, phone, address);
                }
            }
        }catch (SQLException e){
            e.printStackTrace();
        }
        return supplierObj;
    }


}
