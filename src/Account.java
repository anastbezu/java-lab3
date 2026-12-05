import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Банковский счет клиента с потокобезопасными операциями изменения баланса.
 * Для хранения суммы используется {@link BigDecimal}, чтобы избежать ошибок округления.
 */
public class Account implements Comparable<Account> {
    private final int id;
    private final String ownerName;
    private BigDecimal balance;
    private boolean blocked;

    /**
     * Создает новый банковский счет.
     *
     * @param id уникальный положительный номер счета
     * @param ownerName имя владельца счета
     * @param initialBalance начальный баланс (не может быть отрицательным)
     * @throws IllegalArgumentException если переданы некорректные параметры
     */
    public Account(int id, String ownerName, BigDecimal initialBalance) {
        if (id <= 0) {
            throw new IllegalArgumentException("Номер счета должен быть положительным");
        }
        if (ownerName == null || ownerName.trim().isEmpty()) {
            throw new IllegalArgumentException("Имя владельца не может быть пустым");
        }
        if (initialBalance == null || initialBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Начальный баланс не может быть отрицательным");
        }
        if (initialBalance.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Сумма не может содержать больше 2 знаков после запятой");
        }

        this.id = id;
        this.ownerName = ownerName.trim();
        this.balance = initialBalance.setScale(2, RoundingMode.HALF_UP);
        this.blocked = false;
    }

    public int getId() {
        return id;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public synchronized BigDecimal getBalance() {
        return balance;
    }

    public synchronized boolean isBlocked() {
        return blocked;
    }

    /**
     * Устанавливает статус блокировки счета.
     *
     * @param blocked true — заблокировать счет, false — разблокировать
     */
    public synchronized void setBlocked(boolean blocked) {
        this.blocked = blocked;
    }

    /**
     * Пополняет счет на указанную сумму.
     *
     * @param amount положительная сумма пополнения
     * @throws IllegalArgumentException если сумма некорректна
     * @throws IllegalStateException если счет заблокирован
     */
    public synchronized void deposit(BigDecimal amount) {
        validatePositiveAmount(amount);
        if (blocked) {
            throw new IllegalStateException("Счет #" + id + " заблокирован");
        }
        balance = balance.add(amount.setScale(2, RoundingMode.HALF_UP));
    }

    /**
     * Снимает указанную сумму со счета, не допуская отрицательного баланса.
     *
     * @param amount положительная сумма снятия
     * @throws IllegalArgumentException если сумма некорректна
     * @throws IllegalStateException если счет заблокирован или недостаточно средств
     */
    public synchronized void withdraw(BigDecimal amount) {
        validatePositiveAmount(amount);
        if (blocked) {
            throw new IllegalStateException("Счет #" + id + " заблокирован");
        }
        BigDecimal normalized = amount.setScale(2, RoundingMode.HALF_UP);
        if (balance.compareTo(normalized) < 0) {
            throw new IllegalStateException("Недостаточно средств на счете #" + id);
        }
        balance = balance.subtract(normalized);
    }

    private void validatePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Сумма операции должна быть больше нуля");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Сумма не может содержать больше 2 знаков после запятой");
        }
    }

    @Override
    public int compareTo(Account other) {
        return Integer.compare(this.id, other.id);
    }

    @Override
    public synchronized String toString() {
        String state = blocked ? "ЗАБЛОКИРОВАН" : "АКТИВЕН";
        return String.format("Счет #%d | Владелец: %s | Баланс: %s руб. | Статус: %s",
                id, ownerName, balance.toPlainString(), state);
    }
}
