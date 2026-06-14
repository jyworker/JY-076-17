package com.iyzipay.model.reporting;

import com.iyzipay.model.TransactionDetail;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ReportingTransactionProcessor {

    private final Set<String> processedTransactionKeys;
    private final int maxCacheSize;
    private Long detectedClockDriftMillis;

    public ReportingTransactionProcessor() {
        this(100000);
    }

    public ReportingTransactionProcessor(int maxCacheSize) {
        this.processedTransactionKeys = new HashSet<>();
        this.maxCacheSize = maxCacheSize;
        this.detectedClockDriftMillis = 0L;
    }

    public String buildTransactionKey(TransactionDetail detail) {
        if (detail == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        if (detail.getTransactionId() != null) {
            sb.append(detail.getTransactionId());
        } else {
            sb.append(detail.getPaymentTxId() == null ? "" : detail.getPaymentTxId());
            sb.append("_");
            sb.append(detail.getTransactionDate() == null ? "" : detail.getTransactionDate());
            sb.append("_");
            sb.append(detail.getConversationId() == null ? "" : detail.getConversationId());
        }
        return sb.toString();
    }

    public boolean isDuplicate(TransactionDetail detail) {
        if (detail == null) {
            return true;
        }
        String key = buildTransactionKey(detail);
        if (key == null || key.isEmpty()) {
            return false;
        }
        return processedTransactionKeys.contains(key);
    }

    public boolean markProcessed(TransactionDetail detail) {
        if (detail == null) {
            return false;
        }
        String key = buildTransactionKey(detail);
        if (key == null || key.isEmpty()) {
            return false;
        }
        if (processedTransactionKeys.size() >= maxCacheSize) {
            evictOldEntries();
        }
        return processedTransactionKeys.add(key);
    }

    public List<TransactionDetail> deduplicate(List<TransactionDetail> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            return transactions;
        }
        List<TransactionDetail> unique = new ArrayList<>();
        for (TransactionDetail detail : transactions) {
            if (!isDuplicate(detail)) {
                unique.add(detail);
                markProcessed(detail);
            }
        }
        return unique;
    }

    public List<TransactionDetail> applyDriftCorrection(List<TransactionDetail> transactions,
                                                        SyncCheckpoint checkpoint,
                                                        TenantSyncWindowConfig config) {
        if (transactions == null || transactions.isEmpty()
                || checkpoint == null || config == null
                || !Boolean.TRUE.equals(config.getEnableDriftCorrection())) {
            return transactions;
        }

        long currentTime = System.currentTimeMillis();
        Long lastSyncTimestamp = checkpoint.getLastSyncTimestamp();
        if (lastSyncTimestamp != null) {
            long observedDrift = currentTime - lastSyncTimestamp;
            long maxAllowedDrift = (long) checkpoint.getLookbackMinutes() * 60 * 1000;
            if (Math.abs(observedDrift) > maxAllowedDrift) {
                this.detectedClockDriftMillis = observedDrift;
            }
        }
        return transactions;
    }

    public List<TransactionDetail> compensateLateArrivals(List<TransactionDetail> transactions,
                                                          SyncCheckpoint checkpoint,
                                                          TenantSyncWindowConfig config) {
        if (transactions == null || transactions.isEmpty()
                || checkpoint == null || config == null
                || !Boolean.TRUE.equals(config.getEnableLateArrivalCompensation())) {
            return transactions;
        }
        return transactions;
    }

    public List<TransactionDetail> processFullPipeline(List<TransactionDetail> transactions,
                                                       SyncCheckpoint checkpoint,
                                                       TenantSyncWindowConfig config) {
        if (transactions == null || transactions.isEmpty()) {
            return transactions;
        }
        List<TransactionDetail> result = applyDriftCorrection(transactions, checkpoint, config);
        result = compensateLateArrivals(result, checkpoint, config);
        if (config != null && Boolean.TRUE.equals(config.getEnableDeduplication())) {
            result = deduplicate(result);
        }
        return result;
    }

    public CursorToken advanceCursor(List<TransactionDetail> transactions,
                                     SyncCheckpoint currentCheckpoint) {
        CursorToken nextCursor = new CursorToken();
        if (currentCheckpoint != null) {
            nextCursor.setTransactionDate(currentCheckpoint.getTransactionDate());
            nextCursor.setLastSyncTimestamp(System.currentTimeMillis());
            Integer pageIndex = currentCheckpoint.getLastTransactionId() == null ? 0 :
                    (nextCursor.getPageIndex() == null ? 1 : nextCursor.getPageIndex() + 1);
            nextCursor.setPageIndex(pageIndex);
        }

        if (transactions != null && !transactions.isEmpty()) {
            TransactionDetail last = transactions.stream()
                    .max(Comparator.comparingLong(
                            t -> t.getTransactionId() == null ? 0L : t.getTransactionId()))
                    .orElse(transactions.get(transactions.size() - 1));

            if (last.getTransactionId() != null) {
                Long currentMax = nextCursor.getLastTransactionId();
                if (currentMax == null || last.getTransactionId() > currentMax) {
                    nextCursor.setLastTransactionId(last.getTransactionId());
                }
            }
            if (last.getTransactionDate() != null) {
                nextCursor.setLastTransactionDate(last.getTransactionDate());
            }
        } else if (currentCheckpoint != null) {
            nextCursor.setLastTransactionId(currentCheckpoint.getLastTransactionId());
            nextCursor.setLastTransactionDate(currentCheckpoint.getLastTransactionDate());
        }

        return nextCursor;
    }

    public SyncCheckpoint advanceCheckpoint(List<TransactionDetail> transactions,
                                            SyncCheckpoint currentCheckpoint,
                                            TenantSyncWindowConfig config) {
        SyncCheckpoint next = new SyncCheckpoint();
        if (currentCheckpoint != null) {
            next.setTenantId(currentCheckpoint.getTenantId());
            next.setTransactionDate(currentCheckpoint.getTransactionDate());
            next.setSyncWindowMinutes(currentCheckpoint.getSyncWindowMinutes());
            next.setLookbackMinutes(currentCheckpoint.getLookbackMinutes());
            next.setMaxLagMinutes(currentCheckpoint.getMaxLagMinutes());
            next.setRetries(0);
        }
        if (config != null) {
            if (next.getSyncWindowMinutes() == null) {
                next.setSyncWindowMinutes(config.getSyncWindowMinutes());
            }
            if (next.getLookbackMinutes() == null) {
                next.setLookbackMinutes(config.getLookbackMinutes());
            }
            if (next.getMaxLagMinutes() == null) {
                next.setMaxLagMinutes(config.getMaxLagMinutes());
            }
        }

        next.setLastSyncTimestamp(System.currentTimeMillis());
        next.setLastSuccessfulSyncTimestamp(System.currentTimeMillis());

        if (transactions != null && !transactions.isEmpty()) {
            TransactionDetail last = transactions.stream()
                    .max(Comparator.comparingLong(
                            t -> t.getTransactionId() == null ? 0L : t.getTransactionId()))
                    .orElse(transactions.get(transactions.size() - 1));

            if (last.getTransactionId() != null) {
                Long currentMax = next.getLastTransactionId();
                if (currentMax == null || last.getTransactionId() > currentMax) {
                    next.setLastTransactionId(last.getTransactionId());
                }
            }
            if (last.getTransactionDate() != null) {
                next.setLastTransactionDate(last.getTransactionDate());
            }
        } else if (currentCheckpoint != null) {
            next.setLastTransactionId(currentCheckpoint.getLastTransactionId());
            next.setLastTransactionDate(currentCheckpoint.getLastTransactionDate());
        }

        return next;
    }

    public Long getDetectedClockDriftMillis() {
        return detectedClockDriftMillis;
    }

    public void reset() {
        processedTransactionKeys.clear();
        detectedClockDriftMillis = 0L;
    }

    public int getProcessedCount() {
        return processedTransactionKeys.size();
    }

    private void evictOldEntries() {
        int targetSize = (int) (maxCacheSize * 0.75);
        List<String> keys = new ArrayList<>(processedTransactionKeys);
        int removeCount = processedTransactionKeys.size() - targetSize;
        for (int i = 0; i < removeCount && i < keys.size(); i++) {
            processedTransactionKeys.remove(keys.get(i));
        }
    }
}
