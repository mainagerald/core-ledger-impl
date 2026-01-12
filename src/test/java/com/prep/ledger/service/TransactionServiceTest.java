package com.prep.ledger.service;

import com.prep.ledger.domain.Account;
import com.prep.ledger.domain.enums.AccountType;
import com.prep.ledger.domain.enums.Currency;
import com.prep.ledger.domain.JournalEntry;
import com.prep.ledger.dto.JournalEntryLineRequest;
import com.prep.ledger.dto.JournalEntryResponse;
import com.prep.ledger.dto.PostJournalEntryRequest;
import com.prep.ledger.exception.AccountingException;
import com.prep.ledger.repository.AccountRepository;
import com.prep.ledger.repository.JournalEntryRepository;
import com.prep.ledger.service.impl.TransactionServiceImpl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private JournalEntryRepository journalEntryRepository;

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private TransactionServiceImpl transactionService;

    private Account cashAccount;
    private Account loansReceivableAccount;

    @BeforeEach
    void setUp() {
        cashAccount = Account.builder()
                .id(1L)
                .code("1111")
                .name("M-Pesa Cash Account")
                .accountType(AccountType.ASSET)
                .currency(Currency.KES)
                .build();

        loansReceivableAccount = Account.builder()
                .id(2L)
                .code("1200")
                .name("Loans Receivable")
                .accountType(AccountType.ASSET)
                .currency(Currency.KES)
                .build();
    }

    @Test
    void testPostJournalEntry_ValidEntry_Success() {
        PostJournalEntryRequest request = PostJournalEntryRequest.builder()
                .idempotencyKey("test-key-001")
                .description("Test transaction")
                .entries(Arrays.asList(
                        JournalEntryLineRequest.builder()
                                .accountCode("1200")
                                .debit(new BigDecimal("1000.00"))
                                .credit(BigDecimal.ZERO)
                                .build(),
                        JournalEntryLineRequest.builder()
                                .accountCode("1111")
                                .debit(BigDecimal.ZERO)
                                .credit(new BigDecimal("1000.00"))
                                .build()
                ))
                .build();

        when(journalEntryRepository.findByIdempotencyKey(anyString())).thenReturn(Optional.empty());
        when(accountRepository.findByCode("1200")).thenReturn(Optional.of(loansReceivableAccount));
        when(accountRepository.findByCode("1111")).thenReturn(Optional.of(cashAccount));
        when(journalEntryRepository.save(any(JournalEntry.class))).thenAnswer(i -> i.getArgument(0));

        JournalEntryResponse response = transactionService.postJournalEntry(request);

        assertNotNull(response);
        assertFalse(response.getAlreadyExists());
        assertEquals("test-key-001", response.getIdempotencyKey());
        assertEquals(2, response.getLines().size());
        verify(journalEntryRepository, times(1)).save(any(JournalEntry.class));
    }

    @Test
    void testPostJournalEntry_Idempotency_ReturnsExisting() {
        PostJournalEntryRequest request = PostJournalEntryRequest.builder()
                .idempotencyKey("existing-key")
                .description("Test transaction")
                .entries(Arrays.asList(
                        JournalEntryLineRequest.builder()
                                .accountCode("1200")
                                .debit(new BigDecimal("1000.00"))
                                .credit(BigDecimal.ZERO)
                                .build(),
                        JournalEntryLineRequest.builder()
                                .accountCode("1111")
                                .debit(BigDecimal.ZERO)
                                .credit(new BigDecimal("1000.00"))
                                .build()
                ))
                .build();

        JournalEntry existingEntry = JournalEntry.builder()
                .id(1L)
                .idempotencyKey("existing-key")
                .description("Test transaction")
                .currency(Currency.KES)
                .build();

        when(journalEntryRepository.findByIdempotencyKey("existing-key")).thenReturn(Optional.of(existingEntry));

        JournalEntryResponse response = transactionService.postJournalEntry(request);

        assertNotNull(response);
        assertTrue(response.getAlreadyExists());
        assertEquals("existing-key", response.getIdempotencyKey());
        verify(journalEntryRepository, never()).save(any(JournalEntry.class));
    }

    @Test
    void testPostJournalEntry_UnbalancedEntry_ThrowsException() {
        PostJournalEntryRequest request = PostJournalEntryRequest.builder()
                .idempotencyKey("unbalanced-key")
                .description("Unbalanced transaction")
                .entries(Arrays.asList(
                        JournalEntryLineRequest.builder()
                                .accountCode("1200")
                                .debit(new BigDecimal("1000.00"))
                                .credit(BigDecimal.ZERO)
                                .build(),
                        JournalEntryLineRequest.builder()
                                .accountCode("1111")
                                .debit(BigDecimal.ZERO)
                                .credit(new BigDecimal("500.00"))
                                .build()
                ))
                .build();

        when(journalEntryRepository.findByIdempotencyKey(anyString())).thenReturn(Optional.empty());
        when(accountRepository.findByCode("1200")).thenReturn(Optional.of(loansReceivableAccount));
        when(accountRepository.findByCode("1111")).thenReturn(Optional.of(cashAccount));

        AccountingException exception = assertThrows(AccountingException.class, () -> {
            transactionService.postJournalEntry(request);
        });

        assertTrue(exception.getMessage().contains("Debits") && exception.getMessage().contains("must equal credits"));
        verify(journalEntryRepository, never()).save(any(JournalEntry.class));
    }

    @Test
    void testPostJournalEntry_MixedCurrency_ThrowsException() {
        Account usdAccount = Account.builder()
                .id(3L)
                .code("1112")
                .name("USD Cash Account")
                .accountType(AccountType.ASSET)
                .currency(Currency.USD)
                .build();

        PostJournalEntryRequest request = PostJournalEntryRequest.builder()
                .idempotencyKey("mixed-currency-key")
                .description("Mixed currency transaction")
                .entries(Arrays.asList(
                        JournalEntryLineRequest.builder()
                                .accountCode("1200")
                                .debit(new BigDecimal("1000.00"))
                                .credit(BigDecimal.ZERO)
                                .build(),
                        JournalEntryLineRequest.builder()
                                .accountCode("1112")
                                .debit(BigDecimal.ZERO)
                                .credit(new BigDecimal("1000.00"))
                                .build()
                ))
                .build();

        when(journalEntryRepository.findByIdempotencyKey(anyString())).thenReturn(Optional.empty());
        when(accountRepository.findByCode("1200")).thenReturn(Optional.of(loansReceivableAccount));
        when(accountRepository.findByCode("1112")).thenReturn(Optional.of(usdAccount));

        AccountingException exception = assertThrows(AccountingException.class, () -> {
            transactionService.postJournalEntry(request);
        });

        assertTrue(exception.getMessage().contains("same currency"));
        verify(journalEntryRepository, never()).save(any(JournalEntry.class));
    }

    @Test
    void testPostJournalEntry_BothDebitAndCredit_ThrowsException() {
        PostJournalEntryRequest request = PostJournalEntryRequest.builder()
                .idempotencyKey("invalid-line-key")
                .description("Invalid line transaction")
                .entries(Arrays.asList(
                        JournalEntryLineRequest.builder()
                                .accountCode("1200")
                                .debit(new BigDecimal("1000.00"))
                                .credit(new BigDecimal("500.00"))
                                .build(),
                        JournalEntryLineRequest.builder()
                                .accountCode("1111")
                                .debit(BigDecimal.ZERO)
                                .credit(new BigDecimal("500.00"))
                                .build()
                ))
                .build();

        when(journalEntryRepository.findByIdempotencyKey(anyString())).thenReturn(Optional.empty());

        AccountingException exception = assertThrows(AccountingException.class, () -> {
            transactionService.postJournalEntry(request);
        });

        assertTrue(exception.getMessage().contains("cannot have both debit and credit"));
        verify(journalEntryRepository, never()).save(any(JournalEntry.class));
    }
}
