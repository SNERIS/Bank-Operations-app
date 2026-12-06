package com.my1project.my1projecg.service;

import com.my1project.my1projecg.Repository.RoleRepository;
import com.my1project.my1projecg.Repository.TransactionRepository;
import com.my1project.my1projecg.Repository.UserRepository;
import com.my1project.my1projecg.entity.Role;
import com.my1project.my1projecg.entity.Transaction;
import com.my1project.my1projecg.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private UserService userService;

    private User user;
    private Role role;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setUsername("filan");
        user.setPassword("encoded");
        user.setBalance(100.0);

        role = new Role();
        role.setId(1L);
        role.setName("USER");
    }

    // ---------- registerUser ----------

    @Test
    void registerUser_savesUserWithEncodedPasswordAndRole() {
        when(roleRepository.findByName("USER")).thenReturn(Optional.of(role));
        when(passwordEncoder.encode("sekret123")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User saved = userService.registerUser("filan", "sekret123", "USER");

        assertEquals("filan", saved.getUsername());
        assertEquals("encoded", saved.getPassword());
        assertTrue(saved.getRoles().contains(role));
        verify(userRepository).save(any(User.class));
    }

    @Test
    void registerUser_throwsWhenRoleNotFound() {
        when(roleRepository.findByName("GHOST")).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> userService.registerUser("filan", "sekret123", "GHOST"));

        assertTrue(ex.getMessage().contains("GHOST"));
        verify(userRepository, never()).save(any());
    }

    // ---------- depositByUsername ----------

    @Test
    void deposit_addsAmountToBalanceAndSavesTransaction() {
        when(userRepository.findByUsername("filan")).thenReturn(Optional.of(user));

        userService.depositByUsername("filan", 50.0);

        assertEquals(150.0, user.getBalance());
        verify(userRepository).save(user);

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());
        Transaction tx = captor.getValue();
        assertEquals(1L, tx.getSenderId());
        assertEquals(1L, tx.getReceiverId());
        assertEquals(50.0, tx.getAmount());
        assertEquals("DEPOSIT", tx.getType());
        assertNotNull(tx.getTimestamp());
    }

    @Test
    void deposit_throwsWhenUserNotFound() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> userService.depositByUsername("ghost", 50.0));

        verify(transactionRepository, never()).save(any());
    }

    // ---------- withdraw ----------

    @Test
    void withdraw_subtractsAmountAndSavesTransaction() {
        when(userRepository.findByUsername("filan")).thenReturn(Optional.of(user));

        userService.withdraw("filan", 40.0);

        assertEquals(60.0, user.getBalance());
        verify(userRepository).save(user);

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());
        assertEquals("WITHDRAW", captor.getValue().getType());
        assertEquals(40.0, captor.getValue().getAmount());
    }

    @Test
    void withdraw_throwsOnInsufficientFunds() {
        when(userRepository.findByUsername("filan")).thenReturn(Optional.of(user));

        assertThrows(RuntimeException.class,
                () -> userService.withdraw("filan", 500.0));

        assertEquals(100.0, user.getBalance());
        verify(userRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void withdraw_throwsWhenUserNotFound() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> userService.withdraw("ghost", 10.0));
    }

    // ---------- transferMoney ----------

    @Test
    void transfer_movesBalanceAndSavesTransaction() {
        User receiver = new User();
        receiver.setId(2L);
        receiver.setUsername("maria");
        receiver.setBalance(20.0);

        when(userRepository.findByUsername("filan")).thenReturn(Optional.of(user));
        when(userRepository.findByUsername("maria")).thenReturn(Optional.of(receiver));

        userService.transferMoney("filan", "maria", 30.0);

        assertEquals(70.0, user.getBalance());
        assertEquals(50.0, receiver.getBalance());
        verify(userRepository).save(user);
        verify(userRepository).save(receiver);

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());
        Transaction tx = captor.getValue();
        assertEquals(1L, tx.getSenderId());
        assertEquals(2L, tx.getReceiverId());
        assertEquals("TRANSFER", tx.getType());
        assertEquals(30.0, tx.getAmount());
    }

    @Test
    void transfer_throwsWhenSenderNotFound() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> userService.transferMoney("ghost", "maria", 10.0));
    }

    @Test
    void transfer_throwsWhenReceiverNotFound() {
        when(userRepository.findByUsername("filan")).thenReturn(Optional.of(user));
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> userService.transferMoney("filan", "ghost", 10.0));
    }

    @Test
    void transfer_throwsOnInsufficientFunds() {
        User receiver = new User();
        receiver.setId(2L);
        receiver.setBalance(0.0);

        when(userRepository.findByUsername("filan")).thenReturn(Optional.of(user));
        when(userRepository.findByUsername("maria")).thenReturn(Optional.of(receiver));

        assertThrows(RuntimeException.class,
                () -> userService.transferMoney("filan", "maria", 1000.0));

        assertEquals(100.0, user.getBalance());
        assertEquals(0.0, receiver.getBalance());
        verify(transactionRepository, never()).save(any());
    }

    // ---------- getUserHistory ----------

    @Test
    void getUserHistory_returnsTransactions() {
        Transaction tx = new Transaction(1L, 2L, 10.0, "TRANSFER", java.time.LocalDateTime.now());
        when(userRepository.findByUsername("filan")).thenReturn(Optional.of(user));
        when(transactionRepository.findBySenderIdOrReceiverId(1L, 1L)).thenReturn(List.of(tx));

        List<Transaction> history = userService.getUserHistory("filan");

        assertEquals(1, history.size());
        assertEquals(tx, history.get(0));
    }

    @Test
    void getUserHistory_throwsWhenUserNotFound() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> userService.getUserHistory("ghost"));
    }

    // ---------- getBalance ----------

    @Test
    void getBalance_returnsBalanceAsString() {
        when(userRepository.findByUsername("filan")).thenReturn(Optional.of(user));

        assertEquals("100.0", userService.getBalance("filan"));
    }

    @Test
    void getBalance_throwsWhenUserNotFound() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> userService.getBalance("ghost"));
    }
}
