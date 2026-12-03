import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Запись в журнале транзакций банка.
 */
public class Transaction {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final int id;
    private final String type;
    private final int fromAccountId;
    private final int toAccountId;
    private final long amountCents;
    private final LocalDateTime timestamp;
    private final boolean success;
    private final String note;

    public Transaction(int id, String type, int fromAccountId, int toAccountId,
                       long amountCents, LocalDateTime timestamp, boolean success, String note) {
        this.id = id;
        this.type = type;
        this.fromAccountId = fromAccountId;
        this.toAccountId = toAccountId;
        this.amountCents = amountCents;
        this.timestamp = timestamp;
        this.success = success;
        this.note = note;
    }

    /**
     * Проверяет, относится ли транзакция к указанному счету.
     */
    public boolean involvesAccount(int accountId) {
        return fromAccountId == accountId || toAccountId == accountId;
    }

    @Override
    public String toString() {
        String statusText = "ОТКЛОНЕНО";
        if (success) {
            statusText = "УСПЕШНО";
        }

        String direction;
        if (fromAccountId > 0 && toAccountId > 0) {
            direction = "#" + fromAccountId + " -> #" + toAccountId;
        } else if (toAccountId > 0) {
            direction = "на #" + toAccountId;
        } else {
            direction = "со #" + fromAccountId;
        }

        return "#" + id + " [" + timestamp.format(TIME_FORMAT) + "] " + type
                + " | " + direction + " | " + Bank.formatCents(amountCents)
                + " руб. | " + statusText + " (" + note + ")";
    }
}
