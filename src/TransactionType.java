/**
 * Типы банковских операций, фиксируемых в журнале транзакций.
 */
public enum TransactionType {
    DEPOSIT("Пополнение"),
    WITHDRAW("Снятие"),
    TRANSFER("Перевод");

    private final String title;

    TransactionType(String title) {
        this.title = title;
    }

    /**
     * Возвращает текстовое название типа операции.
     *
     * @return название операции на русском языке
     */
    public String getTitle() {
        return title;
    }
}
