package warehouse.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import warehouse.dto.TransactionResponse;
import warehouse.services.TransactionService;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @GetMapping
    public ResponseEntity<List<TransactionResponse>> getAllTransactions() {
        List<TransactionResponse> transactions = transactionService.getAllTransactions();
        return ResponseEntity.ok(transactions);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionResponse> getTransactionById(@PathVariable int id) {
        TransactionResponse transaction = transactionService.getTransactionById(id);
        return ResponseEntity.ok(transaction);
    }

    @GetMapping("/product/{id}")
    public ResponseEntity<List<TransactionResponse>> getTransactionsByProduct(@PathVariable int id) {
        List<TransactionResponse> transactions = transactionService.getTransactionsByProductId(id);
        return ResponseEntity.ok(transactions);
    }

    @GetMapping("/employee/{id}")
    public ResponseEntity<List<TransactionResponse>> getTransactionsByEmployee(@PathVariable int id) {
        List<TransactionResponse> transactions = transactionService.getTransactionsByEmployeeId(id);
        return ResponseEntity.ok(transactions);
    }
}