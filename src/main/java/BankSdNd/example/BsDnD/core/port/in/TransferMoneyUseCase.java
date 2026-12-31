package BankSdNd.example.BsDnD.core.port.in;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Input port for money transfer use cases.
 */
public interface TransferMoneyUseCase {
    /**
     * @param requesterId the id of the authenticated user; must be the holder of the origin account.
     */
    void transfer(UUID requesterId, String originAccountNumber, String destinationAccountNumber,
                  BigDecimal value, String transactionPassword);
}
