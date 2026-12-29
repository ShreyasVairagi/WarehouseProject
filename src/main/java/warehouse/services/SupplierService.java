package warehouse.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import warehouse.dao.ProductDAO;
import warehouse.dao.SupplierDAO;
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

    private static final Logger log = LoggerFactory.getLogger(SupplierService.class);

    private SupplierResponse mapToResponse(Supplier supplier) {
        if (supplier == null) {
            throw new SupplierNotFoundException("Supplier cannot be null.");
        }

        return new SupplierResponse(
                supplier.getId(),
                supplier.getName(),
                supplier.getPhone(),
                supplier.getEmail(),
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

        return mapToResponse(supplier);
    }

    public SupplierResponse addSupplier(Supplier supplier) {
        if (supplier == null) {
            throw new SupplierNotFoundException("Supplier cannot be null.");
        }
        int generatedID = supplierDAO.add(supplier);
        log.info("Created supplier ID {} ('{}')", generatedID, supplier.getName());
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
            log.warn("Attempted to update supplier with null payload");
            throw new SupplierNotFoundException("Supplier cannot be null.");
        }
        Supplier existing = supplierDAO.findSingleSupplier(updatedSupplier.getId());
        if (existing == null) {
            log.warn("Supplier with ID {} not found during update", updatedSupplier.getId());
            throw new SupplierNotFoundException("Supplier with ID " + updatedSupplier.getId() + " not found.");
        }
        int generatedID = supplierDAO.update(updatedSupplier);

        log.info("Updated supplier ID {} ('{}')", generatedID, updatedSupplier.getName());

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
            log.warn("Supplier with ID {} not found during delete", supplierId);
            throw new SupplierNotFoundException("Supplier with ID " + supplierId + " not found.");
        }

        int productCount = productDAO.countBySupplierId(supplierId);
        if (productCount > 0) {
            log.warn("Cannot delete supplier ID {} ('{}'): {} product(s) still reference it",
                    supplierId, existing.getName(), productCount);
            throw new SupplierDeletionConflictException(
                    "Cannot delete supplier with ID " + supplierId +
                            " because " + productCount + " product(s) still reference it."
            );
        }

        boolean success = supplierDAO.delete(supplierId);
        if (!success) {
            log.warn("Failed to remove supplier ID {} ('{}')", supplierId, existing.getName());
            throw new IllegalStateException("Failed to remove supplier with ID " + supplierId + ".");
        }

        log.info("Deleted supplier ID {} ('{}')", supplierId, existing.getName());
    }

    public boolean supplierExists(int supplierId) {
        return supplierDAO.findSingleSupplier(supplierId) != null;
    }


}
