package com.iyzipay.model.reporting;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

import java.io.Serializable;

public class SyncCheckpoint implements Serializable {

    private static final long serialVersionUID = 1L;

    private String tenantId;
    private String transactionDate;
    private Long lastTransactionId;
    private String lastTransactionDate;
    private Long lastSyncTimestamp;
    private Long lastSuccessfulSyncTimestamp;
    private Integer syncWindowMinutes;
    private Integer lookbackMinutes;
    private Integer maxLagMinutes;
    private Boolean snapshotCompleted;
    private Integer retries;

    public SyncCheckpoint() {
        this.lookbackMinutes = 5;
        this.maxLagMinutes = 60;
        this.syncWindowMinutes = 1440;
        this.retries = 0;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public String getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(String transactionDate) {
        this.transactionDate = transactionDate;
    }

    public Long getLastTransactionId() {
        return lastTransactionId;
    }

    public void setLastTransactionId(Long lastTransactionId) {
        this.lastTransactionId = lastTransactionId;
    }

    public String getLastTransactionDate() {
        return lastTransactionDate;
    }

    public void setLastTransactionDate(String lastTransactionDate) {
        this.lastTransactionDate = lastTransactionDate;
    }

    public Long getLastSyncTimestamp() {
        return lastSyncTimestamp;
    }

    public void setLastSyncTimestamp(Long lastSyncTimestamp) {
        this.lastSyncTimestamp = lastSyncTimestamp;
    }

    public Long getLastSuccessfulSyncTimestamp() {
        return lastSuccessfulSyncTimestamp;
    }

    public void setLastSuccessfulSyncTimestamp(Long lastSuccessfulSyncTimestamp) {
        this.lastSuccessfulSyncTimestamp = lastSuccessfulSyncTimestamp;
    }

    public Integer getSyncWindowMinutes() {
        return syncWindowMinutes;
    }

    public void setSyncWindowMinutes(Integer syncWindowMinutes) {
        this.syncWindowMinutes = syncWindowMinutes;
    }

    public Integer getLookbackMinutes() {
        return lookbackMinutes;
    }

    public void setLookbackMinutes(Integer lookbackMinutes) {
        this.lookbackMinutes = lookbackMinutes;
    }

    public Integer getMaxLagMinutes() {
        return maxLagMinutes;
    }

    public void setMaxLagMinutes(Integer maxLagMinutes) {
        this.maxLagMinutes = maxLagMinutes;
    }

    public Boolean getSnapshotCompleted() {
        return snapshotCompleted;
    }

    public void setSnapshotCompleted(Boolean snapshotCompleted) {
        this.snapshotCompleted = snapshotCompleted;
    }

    public Integer getRetries() {
        return retries;
    }

    public void setRetries(Integer retries) {
        this.retries = retries;
    }

    public CursorToken toCursorToken() {
        CursorToken token = new CursorToken();
        token.setLastTransactionId(this.lastTransactionId);
        token.setLastTransactionDate(this.lastTransactionDate);
        token.setLastSyncTimestamp(this.lastSyncTimestamp);
        token.setTransactionDate(this.transactionDate);
        return token;
    }

    public static SyncCheckpoint fromCursorToken(CursorToken token, String tenantId) {
        SyncCheckpoint checkpoint = new SyncCheckpoint();
        checkpoint.setTenantId(tenantId);
        if (token != null) {
            checkpoint.setLastTransactionId(token.getLastTransactionId());
            checkpoint.setLastTransactionDate(token.getLastTransactionDate());
            checkpoint.setLastSyncTimestamp(token.getLastSyncTimestamp());
            checkpoint.setTransactionDate(token.getTransactionDate());
        }
        return checkpoint;
    }

    @Override
    public String toString() {
        return ToStringBuilder.reflectionToString(this, ToStringStyle.MULTI_LINE_STYLE);
    }
}
