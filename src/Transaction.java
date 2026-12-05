import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Запись в журнале транзакций банка.
 */
public class Transaction {
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final int id;
    private final TransactionType type;
    private final Integer fromAccountId;
    private final Integer toAccountId;
    private final BigDecimal amount;
    private final LocalDateTime timestamp;
    private final boolean success;
    private final String comment;

    /**
     * Создает новую запись о транзакции.
     *
     * @param id уникальный номер транзакции
     * @param type тип операции
     * @param fromAccountId номер счета отправителя (может быть null при пополнении)
     * @param toAccountId номер счета получателя (может быть null при снятии)
     * @param amount сумма операции
     * @param timestamp дата и время операции
     * @param success признак успешного выполнения
     * @param comment пояснение к результату операции
     */
    public Transaction(int id,
                       TransactionType type,
                       Integer fromAccountId,
                       Integer toAccountId,
                       BigDecimal amount,
                       LocalDateTime timestamp,
                       boolean success,
                       String comment) {
        this.id = id;
        this.type = type;
        this.fromAccountId = fromAccountId;
        this.toAccountId = toAccountId;
        this.amount = amount;
        this.timestamp = timestamp;
        this.success = success;
        this.comment = comment;
    }

    public int getId() {
        return id;
    }

    public TransactionType getType() {
        return type;
    }

    public Integer getFromAccountId() {
        return fromAccountId;
    }

    public Integer getToAccountId() {
        return toAccountId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getComment() {
        return comment;
    }

    /**
     * Проверяет, участвовал ли указанный счет в данной транзакции.
     *
     * @param accountId номер счета
     * @return true, если счет был отправителем или получателем
     */
    public boolean involvesAccount(int accountId) {
        boolean isFrom = fromAccountId != null && fromAccountId == accountId;
        boolean isTo = toAccountId != null && toAccountId == accountId;
        return isFrom || isTo;
    }

    @Override
    public String toString() {
        String statusText = success ? "УСПЕШНО" : "ОТКЛОНЕНО";
        String accountsInfo;
        if (type == TransactionType.TRANSFER) {
            accountsInfo = "со счета #" + fromAccountId + " на счет #" + toAccountId;
        } else if (type == TransactionType.DEPOSIT) {
            accountsInfo = "на счет #" + toAccountId;
        } else {
            accountsInfo = "со счета #" + fromAccountId;
        }

        return String.format("#%d [%s] %s | %s | Сумма: %s руб. | %s (%s)",
                id,
                timestamp.format(TIME_FORMAT),
                type.getTitle(),
                accountsInfo,
                amount.toPlainString(),
                statusText,
                comment);
    }
}
