/**
 * Итоги многопоточной симуляции случайных переводов.
 */
public class SimulationReport {
    private final int threadCount;
    private final int totalTransfers;
    private final int successCount;
    private final int failedCount;
    private final long balanceBeforeCents;
    private final long balanceAfterCents;
    private final long durationMs;

    public SimulationReport(int threadCount, int totalTransfers, int successCount, int failedCount,
                            long balanceBeforeCents, long balanceAfterCents, long durationMs) {
        this.threadCount = threadCount;
        this.totalTransfers = totalTransfers;
        this.successCount = successCount;
        this.failedCount = failedCount;
        this.balanceBeforeCents = balanceBeforeCents;
        this.balanceAfterCents = balanceAfterCents;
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

    public long getBalanceBeforeCents() {
        return balanceBeforeCents;
    }

    public long getBalanceAfterCents() {
        return balanceAfterCents;
    }

    public long getDurationMs() {
        return durationMs;
    }

    /**
     * Проверяет, совпала ли общая сумма средств до и после переводов.
     */
    public boolean isBalancePreserved() {
        return balanceBeforeCents == balanceAfterCents;
    }
}
