package com.iyzipay.model.reporting;

import java.io.Serializable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

public class TenantSyncWindowConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final Map<String, TenantSyncWindowConfig> TENANT_CONFIG_CACHE = new ConcurrentHashMap<>();

    private static final int DEFAULT_SYNC_WINDOW_MINUTES = 1440;
    private static final int DEFAULT_LOOKBACK_MINUTES = 5;
    private static final int DEFAULT_MAX_LAG_MINUTES = 60;
    private static final int DEFAULT_PAGE_SIZE = 100;
    private static final int DEFAULT_MAX_RETRIES = 3;

    private String tenantId;
    private Integer syncWindowMinutes;
    private Integer lookbackMinutes;
    private Integer maxLagMinutes;
    private Integer pageSize;
    private Integer maxRetries;
    private Boolean enableDriftCorrection;
    private Boolean enableLateArrivalCompensation;
    private Boolean enableDeduplication;

    public TenantSyncWindowConfig() {
        this.syncWindowMinutes = DEFAULT_SYNC_WINDOW_MINUTES;
        this.lookbackMinutes = DEFAULT_LOOKBACK_MINUTES;
        this.maxLagMinutes = DEFAULT_MAX_LAG_MINUTES;
        this.pageSize = DEFAULT_PAGE_SIZE;
        this.maxRetries = DEFAULT_MAX_RETRIES;
        this.enableDriftCorrection = true;
        this.enableLateArrivalCompensation = true;
        this.enableDeduplication = true;
    }

    public TenantSyncWindowConfig(String tenantId) {
        this();
        this.tenantId = tenantId;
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

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }

    public Integer getMaxRetries() {
        return maxRetries;
    }

    public void setMaxRetries(Integer maxRetries) {
        this.maxRetries = maxRetries;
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

    public static TenantSyncWindowConfig getDefault() {
        return new TenantSyncWindowConfig();
    }

    public static TenantSyncWindowConfig forTenant(String tenantId) {
        if (tenantId == null) {
            return getDefault();
        }
        return TENANT_CONFIG_CACHE.computeIfAbsent(tenantId, TenantSyncWindowConfig::new);
    }

    public static void registerTenantConfig(TenantSyncWindowConfig config) {
        if (config != null && config.getTenantId() != null) {
            TENANT_CONFIG_CACHE.put(config.getTenantId(), config);
        }
    }

    public static void updateTenantConfig(String tenantId, Integer syncWindowMinutes,
                                          Integer lookbackMinutes, Integer pageSize) {
        TenantSyncWindowConfig config = forTenant(tenantId);
        if (syncWindowMinutes != null) {
            config.setSyncWindowMinutes(syncWindowMinutes);
        }
        if (lookbackMinutes != null) {
            config.setLookbackMinutes(lookbackMinutes);
        }
        if (pageSize != null) {
            config.setPageSize(pageSize);
        }
        registerTenantConfig(config);
    }

    public static void clearTenantConfig(String tenantId) {
        if (tenantId != null) {
            TENANT_CONFIG_CACHE.remove(tenantId);
        }
    }

    public static void clearAll() {
        TENANT_CONFIG_CACHE.clear();
    }

    public SyncCheckpoint toCheckpoint() {
        SyncCheckpoint checkpoint = new SyncCheckpoint();
        checkpoint.setTenantId(this.tenantId);
        checkpoint.setSyncWindowMinutes(this.syncWindowMinutes);
        checkpoint.setLookbackMinutes(this.lookbackMinutes);
        checkpoint.setMaxLagMinutes(this.maxLagMinutes);
        return checkpoint;
    }
}
