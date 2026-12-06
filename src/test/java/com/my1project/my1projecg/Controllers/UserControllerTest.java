package com.my1project.my1projecg.Controllers;

import com.my1project.my1projecg.dto.TransactionDTO;
import com.my1project.my1projecg.dto.TransferDTO;
import com.my1project.my1projecg.entity.Transaction;
import com.my1project.my1projecg.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private UserController userController;

    private final Principal principal = () -> "filan";

    @Test
    void deposit_callsServiceWithPrincipalUsername() {
        TransactionDTO dto = new TransactionDTO();
        dto.setAmount(50.0);

        ResponseEntity<String> response = userController.deposit(principal, dto);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(userService).depositByUsername("filan", 50.0);
    }

    @Test
    void withdraw_callsServiceWithPrincipalUsername() {
        TransactionDTO dto = new TransactionDTO();
        dto.setAmount(20.0);

        ResponseEntity<String> response = userController.withdraw(principal, dto);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(userService).withdraw("filan", 20.0);
    }

    @Test
    void transfer_callsServiceWithSenderReceiverAndAmount() {
        TransferDTO dto = new TransferDTO();
        dto.setReceiverUsername("maria");
        dto.setAmount(30.0);

        ResponseEntity<String> response = userController.transfer(principal, dto);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(userService).transferMoney("filan", "maria", 30.0);
    }

    @Test
    void history_returnsTransactionsForPrincipal() {
        List<Transaction> transactions = List.of(
                new Transaction(1L, 2L, 10.0, "TRANSFER", LocalDateTime.now()));
        when(userService.getUserHistory("filan")).thenReturn(transactions);

        ResponseEntity<List<Transaction>> response = userController.getHistory(principal);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());
    }

    @Test
    void balance_returnsBalanceString() {
        when(userService.getBalance("filan")).thenReturn("100.0");

        ResponseEntity<String> response = userController.getBalance(principal);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("100.0", response.getBody());
    }
}
