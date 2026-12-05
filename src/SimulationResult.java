import java.math.BigDecimal;

/**
 * Итоговые показатели многопоточной симуляции случайных переводов.
 */
public class SimulationResult {
    private final int threadCount;
    private final int totalTransfers;
    private final int successCount;
    private final int failedCount;
    private final BigDecimal totalBalanceBefore;
    private final BigDecimal totalBalanceAfter;
    private final long durationMs;

    /**
     * Создает объект с результатами симуляции.
     *
     * @param threadCount количество задействованных потоков
     * @param totalTransfers общее число попыток перевода
     * @param successCount число успешных переводов
     * @param failedCount число отклоненных переводов
     * @param totalBalanceBefore общая сумма средств в банке до симуляции
     * @param totalBalanceAfter общая сумма средств в банке после симуляции
     * @param durationMs длительность выполнения в миллисекундах
     */
    public SimulationResult(int threadCount,
                            int totalTransfers,
                            int successCount,
                            int failedCount,
                            BigDecimal totalBalanceBefore,
                            BigDecimal totalBalanceAfter,
                            long durationMs) {
        this.threadCount = threadCount;
        this.totalTransfers = totalTransfers;
        this.successCount = successCount;
        this.failedCount = failedCount;
        this.totalBalanceBefore = totalBalanceBefore;
        this.totalBalanceAfter = totalBalanceAfter;
        this.durationMs = durationMs;
    }

    public int getThreadCount() {
        return threadCount;
    }

    public int getTotalTransfers() {
        return totalTransfers;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public int getFailedCount() {
        return failedCount;
    }

    public BigDecimal getTotalBalanceBefore() {
        return totalBalanceBefore;
    }

    public BigDecimal getTotalBalanceAfter() {
        return totalBalanceAfter;
    }

    public long getDurationMs() {
        return durationMs;
    }

    /**
     * Проверяет, сохранилась ли общая сумма денежных средств в банке.
     *
     * @return true, если баланс до и после симуляции совпадает
     */
    public boolean isTotalBalancePreserved() {
        return totalBalanceBefore.compareTo(totalBalanceAfter) == 0;
    }
}
