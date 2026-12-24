package warehouse.services;

import org.springframework.stereotype.Service;
import warehouse.dao.TransactionDAO;
import warehouse.dto.TransactionResponse;
import warehouse.exceptions.TransactionNotFoundException;
import warehouse.model.Transaction;

import java.util.ArrayList;
import java.util.List;

@Service
public class TransactionService {

    private final TransactionDAO transactionDAO;

    public TransactionService(TransactionDAO transactionDAO) {
        this.transactionDAO = transactionDAO;
    }

    public List<TransactionResponse> getAllTransactions() {
        return toResponses(transactionDAO.viewAllTransactions());
    }

    public TransactionResponse getTransactionById(int id) {
        Transaction transaction = transactionDAO.findById(id);
        if (transaction == null) {
            throw new TransactionNotFoundException("Transaction not found with ID: " + id);
        }
        return toResponse(transaction);
    }

    public List<TransactionResponse> getTransactionsByProductId(int productId) {
        return toResponses(transactionDAO.getProductTransactionHistory(productId));
    }

    public List<TransactionResponse> getTransactionsByEmployeeId(int employeeId) {
        return toResponses(transactionDAO.getEmployeeTransactionHistory(employeeId));
    }

    private List<TransactionResponse> toResponses(List<Transaction> transactions) {
        List<TransactionResponse> responses = new ArrayList<>(transactions.size());
        for (Transaction transaction : transactions) {
            responses.add(toResponse(transaction));
        }
        return responses;
    }

    private TransactionResponse toResponse(Transaction transaction) {
        Integer productId = transaction.getProduct() != null
                ? transaction.getProduct().getId()
                : null;
        int employeeId = transaction.getEmployee() != null
                ? transaction.getEmployee().getId()
                : 0;

        return new TransactionResponse(
                transaction.getId(),
                productId,
                transaction.getProductName(),
                employeeId,
                transaction.getType(),
                transaction.getQuantity(),
                transaction.getDate(),
                transaction.getTime()
        );
    }
}