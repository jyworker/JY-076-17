package com.iyzipay.request;

import com.iyzipay.Request;
import com.iyzipay.ToStringRequestBuilder;
import com.iyzipay.model.reporting.CursorToken;
import com.iyzipay.model.reporting.SyncCheckpoint;
import com.iyzipay.model.reporting.SyncMode;
import com.iyzipay.model.reporting.TenantSyncWindowConfig;

public class ReportingPaymentTransactionRequest extends Request {

    private String transactionDate;
    private Integer page;

    private String syncMode;
    private String cursor;
    private Long lastTransactionId;
    private String lastTransactionDate;
    private Long lastSyncTimestamp;
    private Integer pageSize;
    private String tenantId;
    private Integer syncWindowMinutes;
    private Integer lookbackMinutes;
    private Integer maxLagMinutes;
    private Boolean enableDriftCorrection;
    private Boolean enableLateArrivalCompensation;
    private Boolean enableDeduplication;

    public String getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(String transactionDate) {
        this.transactionDate = transactionDate;
    }

    public Integer getPage() {
        return page;
    }

    public void setPage(Integer page) {
        this.page = page;
    }

    public String getSyncMode() {
        return syncMode;
    }

    public void setSyncMode(String syncMode) {
        this.syncMode = syncMode;
    }

    public void setSyncModeEnum(SyncMode syncMode) {
        this.syncMode = syncMode == null ? null : syncMode.getValue();
    }

    public SyncMode resolveSyncMode() {
        return SyncMode.fromValue(this.syncMode);
    }

    public String getCursor() {
        return cursor;
    }

    public void setCursor(String cursor) {
        this.cursor = cursor;
    }

    public void setCursorToken(CursorToken cursorToken) {
        this.cursor = cursorToken == null ? null : cursorToken.serialize();
        if (cursorToken != null) {
            if (this.lastTransactionId == null) {
                this.lastTransactionId = cursorToken.getLastTransactionId();
            }
            if (this.lastTransactionDate == null) {
                this.lastTransactionDate = cursorToken.getLastTransactionDate();
            }
            if (this.lastSyncTimestamp == null) {
                this.lastSyncTimestamp = cursorToken.getLastSyncTimestamp();
            }
            if (this.transactionDate == null) {
                this.transactionDate = cursorToken.getTransactionDate();
            }
        }
    }

    public CursorToken getCursorToken() {
        if (this.cursor != null && !this.cursor.isEmpty()) {
            return CursorToken.deserialize(this.cursor);
        }
        CursorToken token = new CursorToken();
        token.setLastTransactionId(this.lastTransactionId);
        token.setLastTransactionDate(this.lastTransactionDate);
        token.setLastSyncTimestamp(this.lastSyncTimestamp);
        token.setTransactionDate(this.transactionDate);
        return token;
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

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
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

    public Boolean getEnableDriftCorrection() {
        return enableDriftCorrection;
    }

    public void setEnableDriftCorrection(Boolean enableDriftCorrection) {
        this.enableDriftCorrection = enableDriftCorrection;
    }

    public Boolean getEnableLateArrivalCompensation() {
        return enableLateArrivalCompensation;
    }

    public void setEnableLateArrivalCompensation(Boolean enableLateArrivalCompensation) {
        this.enableLateArrivalCompensation = enableLateArrivalCompensation;
    }

    public Boolean getEnableDeduplication() {
        return enableDeduplication;
    }

    public void setEnableDeduplication(Boolean enableDeduplication) {
        this.enableDeduplication = enableDeduplication;
    }

    public void applyCheckpoint(SyncCheckpoint checkpoint) {
        if (checkpoint == null) {
            return;
        }
        this.tenantId = checkpoint.getTenantId();
        this.transactionDate = checkpoint.getTransactionDate();
        this.lastTransactionId = checkpoint.getLastTransactionId();
        this.lastTransactionDate = checkpoint.getLastTransactionDate();
        this.lastSyncTimestamp = checkpoint.getLastSyncTimestamp();
        if (this.syncWindowMinutes == null) {
            this.syncWindowMinutes = checkpoint.getSyncWindowMinutes();
        }
        if (this.lookbackMinutes == null) {
            this.lookbackMinutes = checkpoint.getLookbackMinutes();
        }
        if (this.maxLagMinutes == null) {
            this.maxLagMinutes = checkpoint.getMaxLagMinutes();
        }
    }

    public void applyTenantConfig(TenantSyncWindowConfig config) {
        if (config == null) {
            return;
        }
        if (this.tenantId == null) {
            this.tenantId = config.getTenantId();
        }
        if (this.pageSize == null) {
            this.pageSize = config.getPageSize();
        }
        if (this.syncWindowMinutes == null) {
            this.syncWindowMinutes = config.getSyncWindowMinutes();
        }
        if (this.lookbackMinutes == null) {
            this.lookbackMinutes = config.getLookbackMinutes();
        }
        if (this.maxLagMinutes == null) {
            this.maxLagMinutes = config.getMaxLagMinutes();
        }
        if (this.enableDriftCorrection == null) {
            this.enableDriftCorrection = config.getEnableDriftCorrection();
        }
        if (this.enableLateArrivalCompensation == null) {
            this.enableLateArrivalCompensation = config.getEnableLateArrivalCompensation();
        }
        if (this.enableDeduplication == null) {
            this.enableDeduplication = config.getEnableDeduplication();
        }
    }

    public SyncMode resolveEffectiveSyncMode() {
        SyncMode mode = resolveSyncMode();
        if (mode == SyncMode.CLASSIC_PAGING) {
            if (this.cursor != null && !this.cursor.isEmpty()) {
                mode = SyncMode.CURSOR_PAGING;
            } else if (this.lastTransactionId != null || this.lastSyncTimestamp != null) {
                mode = SyncMode.INCREMENTAL_SNAPSHOT;
            }
        }
        return mode;
    }

    @Override
    public String toString() {
        return new ToStringRequestBuilder(this)
                .appendSuper(super.toString())
                .append("transactionDate", transactionDate)
                .append("page", page)
                .append("syncMode", syncMode)
                .append("cursor", cursor)
                .append("lastTransactionId", lastTransactionId)
                .append("lastTransactionDate", lastTransactionDate)
                .append("lastSyncTimestamp", lastSyncTimestamp)
                .append("pageSize", pageSize)
                .append("tenantId", tenantId)
                .append("syncWindowMinutes", syncWindowMinutes)
                .append("lookbackMinutes", lookbackMinutes)
                .append("maxLagMinutes", maxLagMinutes)
                .append("enableDriftCorrection", enableDriftCorrection)
                .append("enableLateArrivalCompensation", enableLateArrivalCompensation)
                .append("enableDeduplication", enableDeduplication)
                .toString();
    }
}
