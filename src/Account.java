/**
 * Модель банковского счета с хранением баланса в копейках.
 */
public class Account implements Comparable<Account> {
    private final int id;
    private final String ownerName;
    private long balanceCents;
    private boolean blocked;

    public Account(int id, String ownerName, long initialBalanceCents) {
        if (id <= 0) {
            throw new IllegalArgumentException("Номер счета должен быть больше нуля");
        }
        if (ownerName == null || ownerName.trim().isEmpty()) {
            throw new IllegalArgumentException("Имя владельца не может быть пустым");
        }
        if (initialBalanceCents < 0) {
            throw new IllegalArgumentException("Начальный баланс не может быть отрицательным");
        }
        this.id = id;
        this.ownerName = ownerName.trim();
        this.balanceCents = initialBalanceCents;
        this.blocked = false;
    }

    public int getId() {
        return id;
    }

    public synchronized long getBalanceCents() {
        return balanceCents;
    }

    public synchronized boolean isBlocked() {
        return blocked;
    }

    public synchronized void setBlocked(boolean blocked) {
        this.blocked = blocked;
    }

    /**
     * Пополняет счет на положительную сумму в копейках.
     */
    public synchronized void deposit(long amountCents) {
        if (amountCents <= 0) {
            throw new IllegalArgumentException("Сумма должна быть больше нуля");
        }
        if (blocked) {
            throw new IllegalStateException("Счет #" + id + " заблокирован");
        }
        balanceCents += amountCents;
    }

    /**
     * Снимает сумму в копейках, не допуская ухода баланса в минус.
     */
    public synchronized void withdraw(long amountCents) {
        if (amountCents <= 0) {
            throw new IllegalArgumentException("Сумма должна быть больше нуля");
        }
        if (blocked) {
            throw new IllegalStateException("Счет #" + id + " заблокирован");
        }
        if (balanceCents < amountCents) {
            throw new IllegalStateException("Недостаточно средств на счете #" + id);
        }
        balanceCents -= amountCents;
    }

    @Override
    public int compareTo(Account other) {
        return Integer.compare(this.id, other.id);
    }

    @Override
    public synchronized String toString() {
        String state = "АКТИВЕН";
        if (blocked) {
            state = "ЗАБЛОКИРОВАН";
        }
        return "Счет #" + id + " | " + ownerName + " | Баланс: "
                + Bank.formatCents(balanceCents) + " руб. | " + state;
    }
}
