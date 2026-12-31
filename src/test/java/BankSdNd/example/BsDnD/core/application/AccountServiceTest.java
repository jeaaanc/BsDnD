package BankSdNd.example.BsDnD.core.application;

import BankSdNd.example.BsDnD.core.domain.exception.*;
import BankSdNd.example.BsDnD.core.domain.model.Account;
import BankSdNd.example.BsDnD.core.domain.model.BankUser;
import BankSdNd.example.BsDnD.core.domain.service.AccountNumberGenerator;
import BankSdNd.example.BsDnD.core.port.out.AccountRepositoryPort;
import BankSdNd.example.BsDnD.core.port.out.BankUserRepositoryPort;
import BankSdNd.example.BsDnD.core.port.out.PasswordEncoderPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepositoryPort accountRepository;
    @Mock
    private BankUserRepositoryPort bankUserRepository;
    @Mock
    private AccountNumberGenerator accountNumberGenerator;
    @Mock
    private PasswordEncoderPort passwordEncoder;

    @InjectMocks
    private AccountService accountService;

    private final String DEFAULT_CPF = "12345678900";
    private final String DEFAULT_TX_PASSWORD = "1234";
    private final String ENCODED_PASSWORD = "encoded";
    private final String GENERATED_ACCOUNT_NUMBER = "12345-6";
    private final String ORIGIN_ACCOUNT_NUM = "1";
    private final String DEST_ACCOUNT_NUM = "2";
    private static final UUID OWNER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER_USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");


    @Test
    @DisplayName("Should create an account when user and password are valid")
    void createAccount_ShouldCreateWhenValid() {

        BankUser user = BankUser.builder().transactionPassword(ENCODED_PASSWORD).build();
        when(bankUserRepository.findByCpf(DEFAULT_CPF)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(any(), eq(ENCODED_PASSWORD))).thenReturn(true);
        when(accountRepository.findAllByCpf(DEFAULT_CPF)).thenReturn(Collections.emptyList());
        when(accountNumberGenerator.generateUniqueAccountNumber()).thenReturn(GENERATED_ACCOUNT_NUMBER);
        when(accountRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Account account = accountService.createAccount(DEFAULT_CPF, DEFAULT_TX_PASSWORD);

        assertNotNull(account);
        assertEquals(GENERATED_ACCOUNT_NUMBER, account.getAccountNumber());
        verify(accountRepository).save(any());
    }

    @Test
    @DisplayName("Should throw InvalidTrasctionPasswordException when transaction password is wrong during creation")
    void createAccount_ShouldThrowInvalidTrasctionPasswordExceptionWhenPasswordWrong() {

        BankUser user = BankUser.builder().transactionPassword(ENCODED_PASSWORD).build();
        String wrongPassword = "wrong";
        when(bankUserRepository.findByCpf(DEFAULT_CPF)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(any(), eq(ENCODED_PASSWORD))).thenReturn(false);

        InvalidTrasctionPasswordException exception = assertThrows(InvalidTrasctionPasswordException.class, () ->
                accountService.createAccount(DEFAULT_CPF, wrongPassword));

        assertEquals("error.password_incorrect", exception.getMessage());
    }

    @Test
    @DisplayName("Should throw BusinessException when user already has 3 accounts")
    void createAccount_ShouldThrowBusinessExceptionWhenTooManyAccounts() {

        BankUser user = BankUser.builder().transactionPassword(ENCODED_PASSWORD).build();
        when(bankUserRepository.findByCpf(DEFAULT_CPF)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(any(), eq(ENCODED_PASSWORD))).thenReturn(true);
        when(accountRepository.findAllByCpf(DEFAULT_CPF)).thenReturn(Collections.nCopies(3, mock(Account.class)));
        // criar um exception personalizada
        BusinessException exception = assertThrows(BusinessException.class, () ->
                accountService.createAccount(DEFAULT_CPF, DEFAULT_TX_PASSWORD));

        assertEquals("error.account_limit", exception.getMessage());
    }

    @Test
    @DisplayName("Should perform transfer when accounts, owner and password are valid")
    void transfer_ShouldTransferWhenValid() {

        BigDecimal transferAmount = new BigDecimal("500");
        BigDecimal expectedOriginBalance = new BigDecimal("500");
        BigDecimal expectedDestBalance = new BigDecimal("500");
        Account origin = originAccountWithBalance("1000");
        Account destination = new Account(DEST_ACCOUNT_NUM, BankUser.builder().id(OTHER_USER_ID).build());

        when(accountRepository.findByAccountNumberAndActiveTrue(ORIGIN_ACCOUNT_NUM)).thenReturn(Optional.of(origin));
        when(accountRepository.findByAccountNumberAndActiveTrue(DEST_ACCOUNT_NUM)).thenReturn(Optional.of(destination));
        when(passwordEncoder.matches(DEFAULT_TX_PASSWORD, ENCODED_PASSWORD)).thenReturn(true);

        accountService.transfer(OWNER_ID, ORIGIN_ACCOUNT_NUM, DEST_ACCOUNT_NUM, transferAmount, DEFAULT_TX_PASSWORD);

        assertEquals(0, expectedOriginBalance.compareTo(origin.getBalance()), "Origin balance mismatch");
        assertEquals(0, expectedDestBalance.compareTo(destination.getBalance()), "Destination balance mismatch");
        verify(accountRepository).save(origin);
        verify(accountRepository).save(destination);
    }

    @Test
    @DisplayName("Should allow transferring the exact full balance")
    void transfer_ShouldTransferExactBalance() {

        Account origin = originAccountWithBalance("100");
        Account destination = new Account(DEST_ACCOUNT_NUM, BankUser.builder().id(OTHER_USER_ID).build());
        when(accountRepository.findByAccountNumberAndActiveTrue(ORIGIN_ACCOUNT_NUM)).thenReturn(Optional.of(origin));
        when(accountRepository.findByAccountNumberAndActiveTrue(DEST_ACCOUNT_NUM)).thenReturn(Optional.of(destination));
        when(passwordEncoder.matches(DEFAULT_TX_PASSWORD, ENCODED_PASSWORD)).thenReturn(true);

        accountService.transfer(OWNER_ID, ORIGIN_ACCOUNT_NUM, DEST_ACCOUNT_NUM, new BigDecimal("100"), DEFAULT_TX_PASSWORD);

        assertEquals(0, BigDecimal.ZERO.compareTo(origin.getBalance()));
        assertEquals(0, new BigDecimal("100").compareTo(destination.getBalance()));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "-1"})
    @DisplayName("Should throw ValidationException when transfer amount is null or non-positive")
    void transfer_ShouldThrowValidationExceptionWhenAmountInvalid(String amountStr) {

        BigDecimal amount = amountStr == null ? null : new BigDecimal(amountStr);

        ValidationException exception = assertThrows(ValidationException.class, () ->
                accountService.transfer(OWNER_ID, ORIGIN_ACCOUNT_NUM, DEST_ACCOUNT_NUM, amount, DEFAULT_TX_PASSWORD));

        assertEquals("error.amount_positive", exception.getMessage());
        verifyNoInteractions(accountRepository);
    }

    @Test
    @DisplayName("Should throw SameAccountTransferException and not create money when origin equals destination")
    void transfer_ShouldRejectSameAccount() {

        SameAccountTransferException exception = assertThrows(SameAccountTransferException.class, () ->
                accountService.transfer(OWNER_ID, ORIGIN_ACCOUNT_NUM, ORIGIN_ACCOUNT_NUM,
                        new BigDecimal("10"), DEFAULT_TX_PASSWORD));

        assertEquals("error.same_account_transfer", exception.getMessage());
        verify(accountRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw AccountNotFoundException when origin account does not exist")
    void transfer_ShouldThrowWhenOriginNotFound() {

        when(accountRepository.findByAccountNumberAndActiveTrue(ORIGIN_ACCOUNT_NUM)).thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class, () ->
                accountService.transfer(OWNER_ID, ORIGIN_ACCOUNT_NUM, DEST_ACCOUNT_NUM,
                        new BigDecimal("10"), DEFAULT_TX_PASSWORD));

        verify(accountRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw AccountNotFoundException and leave origin untouched when destination does not exist")
    void transfer_ShouldThrowWhenDestinationNotFound() {

        Account origin = originAccountWithBalance("1000");
        when(accountRepository.findByAccountNumberAndActiveTrue(ORIGIN_ACCOUNT_NUM)).thenReturn(Optional.of(origin));
        when(accountRepository.findByAccountNumberAndActiveTrue(DEST_ACCOUNT_NUM)).thenReturn(Optional.empty());
        when(passwordEncoder.matches(DEFAULT_TX_PASSWORD, ENCODED_PASSWORD)).thenReturn(true);

        assertThrows(AccountNotFoundException.class, () ->
                accountService.transfer(OWNER_ID, ORIGIN_ACCOUNT_NUM, DEST_ACCOUNT_NUM,
                        new BigDecimal("10"), DEFAULT_TX_PASSWORD));

        assertEquals(0, new BigDecimal("1000").compareTo(origin.getBalance()));
        verify(accountRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw UnauthorizedOperationException when requester is not the origin holder")
    void transfer_ShouldThrowWhenRequesterIsNotOwner() {

        Account origin = originAccountWithBalance("1000");
        when(accountRepository.findByAccountNumberAndActiveTrue(ORIGIN_ACCOUNT_NUM)).thenReturn(Optional.of(origin));

        UnauthorizedOperationException exception = assertThrows(UnauthorizedOperationException.class, () ->
                accountService.transfer(OTHER_USER_ID, ORIGIN_ACCOUNT_NUM, DEST_ACCOUNT_NUM,
                        new BigDecimal("10"), DEFAULT_TX_PASSWORD));

        assertEquals("error.unauthorized_operation", exception.getMessage());
        assertEquals(0, new BigDecimal("1000").compareTo(origin.getBalance()));
        verify(accountRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    @DisplayName("Should throw InvalidTrasctionPasswordException when transaction password is wrong on transfer")
    void transfer_ShouldThrowWhenPasswordWrong() {

        Account origin = originAccountWithBalance("1000");
        when(accountRepository.findByAccountNumberAndActiveTrue(ORIGIN_ACCOUNT_NUM)).thenReturn(Optional.of(origin));
        when(passwordEncoder.matches("wrong", ENCODED_PASSWORD)).thenReturn(false);

        InvalidTrasctionPasswordException exception = assertThrows(InvalidTrasctionPasswordException.class, () ->
                accountService.transfer(OWNER_ID, ORIGIN_ACCOUNT_NUM, DEST_ACCOUNT_NUM,
                        new BigDecimal("10"), "wrong"));

        assertEquals("error.password_incorrect", exception.getMessage());
        assertEquals(0, new BigDecimal("1000").compareTo(origin.getBalance()));
        verify(accountRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw InsufficientBalanceException and not save when balance is not enough")
    void transfer_ShouldThrowWhenBalanceInsufficient() {

        Account origin = originAccountWithBalance("50");
        Account destination = new Account(DEST_ACCOUNT_NUM, BankUser.builder().id(OTHER_USER_ID).build());
        when(accountRepository.findByAccountNumberAndActiveTrue(ORIGIN_ACCOUNT_NUM)).thenReturn(Optional.of(origin));
        when(accountRepository.findByAccountNumberAndActiveTrue(DEST_ACCOUNT_NUM)).thenReturn(Optional.of(destination));
        when(passwordEncoder.matches(DEFAULT_TX_PASSWORD, ENCODED_PASSWORD)).thenReturn(true);

        assertThrows(InsufficientBalanceException.class, () ->
                accountService.transfer(OWNER_ID, ORIGIN_ACCOUNT_NUM, DEST_ACCOUNT_NUM,
                        new BigDecimal("100"), DEFAULT_TX_PASSWORD));

        assertEquals(0, new BigDecimal("50").compareTo(origin.getBalance()));
        assertEquals(0, BigDecimal.ZERO.compareTo(destination.getBalance()));
        verify(accountRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should soft delete account when requester is the holder and balance is zero")
    void softDelete_ShouldDeactivateWhenOwner() {

        Account account = originAccountWithBalance("0");
        UUID accountId = UUID.randomUUID();
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

        accountService.softDeleteAccount(accountId, OWNER_ID);

        assertFalse(account.isActive());
        verify(accountRepository).save(account);
    }

    @Test
    @DisplayName("Should throw UnauthorizedOperationException when deleting an account of another user")
    void softDelete_ShouldThrowWhenNotOwner() {

        Account account = originAccountWithBalance("0");
        UUID accountId = UUID.randomUUID();
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

        assertThrows(UnauthorizedOperationException.class, () ->
                accountService.softDeleteAccount(accountId, OTHER_USER_ID));

        assertTrue(account.isActive());
        verify(accountRepository, never()).save(any());
    }

    private Account originAccountWithBalance(String balance) {
        BankUser holder = BankUser.builder().id(OWNER_ID).transactionPassword(ENCODED_PASSWORD).build();
        Account origin = new Account(ORIGIN_ACCOUNT_NUM, holder);
        BigDecimal amount = new BigDecimal(balance);
        if (amount.signum() > 0) {
            origin.deposit(amount);
        }
        return origin;
    }
}
