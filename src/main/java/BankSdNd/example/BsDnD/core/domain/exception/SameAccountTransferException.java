package BankSdNd.example.BsDnD.core.domain.exception;

/**
 * Thrown when a transfer has the same account as origin and destination.
 */
public class SameAccountTransferException extends BusinessException {

    public SameAccountTransferException(String messageKey) {
        super(messageKey);
    }

    public SameAccountTransferException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}
