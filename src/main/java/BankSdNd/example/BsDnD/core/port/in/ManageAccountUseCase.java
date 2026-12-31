package BankSdNd.example.BsDnD.core.port.in;

import java.util.UUID;

/**
 * Input port for account management (update/delete) use cases.
 */
public interface ManageAccountUseCase {
    /**
     * @param requesterId the id of the authenticated user; must be the holder of the account.
     */
    void softDeleteAccount(UUID accountId, UUID requesterId);
}
