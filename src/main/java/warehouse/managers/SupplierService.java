package warehouse.managers;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import warehouse.dao.ProductDAO;
import warehouse.dao.SupplierDAO;
import warehouse.dto.ProductResponse;
import warehouse.dto.SupplierResponse;
import warehouse.exceptions.SupplierDeletionConflictException;
import warehouse.exceptions.SupplierNotFoundException;
import warehouse.model.Supplier;

import java.util.ArrayList;
import java.util.List;

@Service
public class SupplierService {
    private final SupplierDAO supplierDAO;
    private final ProductDAO productDAO;

    public SupplierService(SupplierDAO supplierDAO, ProductDAO productDAO) {
        this.supplierDAO = supplierDAO;
        this.productDAO = productDAO;
    }

    private SupplierResponse mapToResponse(Supplier supplier){
        if (supplier == null) {
            throw new SupplierNotFoundException("Supplier cannot be null.");
        }

        return new SupplierResponse(
                supplier.getId(),
                supplier.getName(),
                supplier.getEmail(),
                supplier.getPhone(),
                supplier.getAddress()
        );
    }

    public List<SupplierResponse> viewAllSuppliers(){
        List<Supplier> suppliers = supplierDAO.viewAll();
        List<SupplierResponse> responses = new ArrayList<>();

        for (Supplier supplier : suppliers){
            responses.add(mapToResponse(supplier));
        }

        return responses;
    }

    public SupplierResponse findSupplier(int supplierId) {
        Supplier supplier = supplierDAO.findSingleSupplier(supplierId);
        if (supplier == null) {
            throw new SupplierNotFoundException("Supplier with ID " + supplierId + " not found.");
        }

        return new SupplierResponse(
                supplier.getId(),
                supplier.getName(),
                supplier.getEmail(),
                supplier.getPhone(),
                supplier.getAddress()
        );
    }

    public SupplierResponse addSupplier(Supplier supplier) {
        if (supplier == null) {
            throw new SupplierNotFoundException("Supplier cannot be null.");
        }
        int generatedID = supplierDAO.add(supplier);
        return new SupplierResponse(
                generatedID,
                supplier.getName(),
                supplier.getEmail(),
                supplier.getPhone(),
                supplier.getAddress()
        );
    }

    public SupplierResponse updateSupplier(Supplier updatedSupplier) {
        if (updatedSupplier == null) {
            throw new SupplierNotFoundException("Supplier cannot be null.");
        }
        Supplier existing = supplierDAO.findSingleSupplier(updatedSupplier.getId());
        if (existing == null) {
            throw new SupplierNotFoundException("Supplier not found!");
        }
        int generatedID = supplierDAO.update(updatedSupplier);

        return new SupplierResponse(
                generatedID,
                updatedSupplier.getName(),
                updatedSupplier.getEmail(),
                updatedSupplier.getPhone(),
                updatedSupplier.getAddress()
        );
    }

    @Transactional
    public void deleteSupplier(int supplierId) {
        Supplier existing = supplierDAO.findSingleSupplier(supplierId);
        if (existing == null) {
            throw new SupplierNotFoundException("Supplier with ID " + supplierId + " not found.");
        }

        int productCount = productDAO.countBySupplierId(supplierId);
        if (productCount > 0) {
            throw new SupplierDeletionConflictException(
                    "Cannot delete supplier with ID " + supplierId +
                            " because " + productCount + " product(s) still reference it."
            );
        }

        boolean success = supplierDAO.delete(supplierId);
        if (!success) {
            throw new IllegalStateException("Failed to remove supplier with ID " + supplierId + ".");
        }
    }

}
