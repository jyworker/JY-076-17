package com.iyzipay.model;

import com.iyzipay.HttpClient;
import com.iyzipay.IyzipayResource;
import com.iyzipay.Options;
import com.iyzipay.Request;
import com.iyzipay.model.reporting.CursorToken;
import com.iyzipay.model.reporting.ReportingTransactionProcessor;
import com.iyzipay.model.reporting.SyncCheckpoint;
import com.iyzipay.model.reporting.SyncMode;
import com.iyzipay.model.reporting.TenantSyncWindowConfig;
import com.iyzipay.request.ReportingPaymentTransactionRequest;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

import java.util.ArrayList;
import java.util.List;

public class ReportingPaymentTransaction extends IyzipayResource {

    private List<TransactionDetail> transactions;
    private Integer currentPage;
    private Integer totalPageCount;

    private String nextCursor;
    private Boolean hasMore;
    private Integer totalCount;
    private String effectiveSyncMode;
    private Long detectedClockDriftMillis;
    private Integer duplicateRemovedCount;
    private Integer lateArrivalCount;
    private String checkpointToken;

    public static ReportingPaymentTransaction create(ReportingPaymentTransactionRequest request, Options options) {
        String path = "/v2/reporting/payment/transactions";
        String uri = options.getBaseUrl() + path + getQueryParams(request);
        return HttpClient.create().get(uri,
                getHttpProxy(options),
                getHttpHeadersV2(path, null, options),
                null,
                ReportingPaymentTransaction.class);
    }

    public static ReportingPaymentTransaction createCursorPaging(ReportingPaymentTransactionRequest request,
                                                                 Options options) {
        if (request != null && request.resolveEffectiveSyncMode() == SyncMode.CLASSIC_PAGING) {
            request.setSyncModeEnum(SyncMode.CURSOR_PAGING);
        }
        return create(request, options);
    }

    public static ReportingPaymentTransaction createIncrementalSnapshot(ReportingPaymentTransactionRequest request,
                                                                        Options options) {
        return createIncrementalSnapshot(request, options, null);
    }

    public static ReportingPaymentTransaction createIncrementalSnapshot(ReportingPaymentTransactionRequest request,
                                                                        Options options,
                                                                        ReportingTransactionProcessor processor) {
        if (request != null && request.resolveEffectiveSyncMode() == SyncMode.CLASSIC_PAGING) {
            request.setSyncModeEnum(SyncMode.INCREMENTAL_SNAPSHOT);
        }
        if (request != null && StringUtils.isNotBlank(request.getTenantId())) {
            TenantSyncWindowConfig config = TenantSyncWindowConfig.forTenant(request.getTenantId());
            request.applyTenantConfig(config);
        }

        ReportingPaymentTransaction response = create(request, options);

        if (response != null && processor != null && response.getTransactions() != null) {
            SyncCheckpoint checkpoint = buildCheckpointFromRequest(request);
            TenantSyncWindowConfig config = request != null && StringUtils.isNotBlank(request.getTenantId())
                    ? TenantSyncWindowConfig.forTenant(request.getTenantId())
                    : TenantSyncWindowConfig.getDefault();

            int originalSize = response.getTransactions().size();
            List<TransactionDetail> processed = processor.processFullPipeline(
                    response.getTransactions(), checkpoint, config);
            response.setTransactions(processed);

            response.setDuplicateRemovedCount(originalSize - processed.size());
            response.setDetectedClockDriftMillis(processor.getDetectedClockDriftMillis());

            SyncCheckpoint nextCheckpoint = processor.advanceCheckpoint(
                    processed, checkpoint, config);
            CursorToken nextCursorToken = processor.advanceCursor(processed, checkpoint);
            response.setNextCursor(nextCursorToken.serialize());
            response.setCheckpointToken(buildCheckpointToken(nextCheckpoint));
            response.setHasMore(processed != null && processed.size() >= (request != null && request.getPageSize() != null ? request.getPageSize() : 100));
            response.setEffectiveSyncMode(SyncMode.INCREMENTAL_SNAPSHOT.getValue());
        }

        return response;
    }

    public static ReportingPaymentTransaction resumeFromCheckpoint(SyncCheckpoint checkpoint,
                                                                   Options options,
                                                                   ReportingTransactionProcessor processor) {
        if (checkpoint == null) {
            throw new IllegalArgumentException("checkpoint must not be null for resume operation");
        }
        ReportingPaymentTransactionRequest request = new ReportingPaymentTransactionRequest();
        request.setSyncModeEnum(SyncMode.INCREMENTAL_SNAPSHOT);
        request.applyCheckpoint(checkpoint);
        if (StringUtils.isNotBlank(checkpoint.getTenantId())) {
            request.setTenantId(checkpoint.getTenantId());
            TenantSyncWindowConfig config = TenantSyncWindowConfig.forTenant(checkpoint.getTenantId());
            request.applyTenantConfig(config);
        }
        return createIncrementalSnapshot(request, options, processor);
    }

    public ReportingPaymentTransaction nextPage(ReportingPaymentTransactionRequest request, Options options) {
        return nextPage(request, options, null);
    }

    public ReportingPaymentTransaction nextPage(ReportingPaymentTransactionRequest request,
                                                Options options,
                                                ReportingTransactionProcessor processor) {
        if (request == null) {
            return null;
        }
        SyncMode mode = request.resolveEffectiveSyncMode();
        if (mode == SyncMode.CLASSIC_PAGING) {
            int next = (this.currentPage == null ? 0 : this.currentPage) + 1;
            request.setPage(next);
            return create(request, options);
        }
        if (this.nextCursor != null && !this.nextCursor.isEmpty()) {
            request.setCursor(this.nextCursor);
        }
        return createIncrementalSnapshot(request, options, processor);
    }

    public boolean hasNextPage() {
        if (Boolean.TRUE.equals(this.hasMore)) {
            return true;
        }
        if (this.nextCursor != null && !this.nextCursor.isEmpty()) {
            return true;
        }
        if (this.currentPage != null && this.totalPageCount != null) {
            return this.currentPage < this.totalPageCount;
        }
        return false;
    }

    public List<TransactionDetail> getDeduplicatedTransactions() {
        if (this.transactions == null || this.transactions.isEmpty()) {
            return this.transactions;
        }
        ReportingTransactionProcessor deduper = new ReportingTransactionProcessor(this.transactions.size() + 100);
        return deduper.deduplicate(this.transactions);
    }

    public SyncCheckpoint toCheckpoint(String tenantId) {
        SyncCheckpoint checkpoint = new SyncCheckpoint();
        checkpoint.setTenantId(tenantId);
        checkpoint.setLastSyncTimestamp(System.currentTimeMillis());
        checkpoint.setLastSuccessfulSyncTimestamp(System.currentTimeMillis());
        if (this.nextCursor != null && !this.nextCursor.isEmpty()) {
            CursorToken token = CursorToken.deserialize(this.nextCursor);
            if (token != null) {
                checkpoint.setLastTransactionId(token.getLastTransactionId());
                checkpoint.setLastTransactionDate(token.getLastTransactionDate());
                checkpoint.setTransactionDate(token.getTransactionDate());
            }
        }
        if (this.transactions != null && !this.transactions.isEmpty() && checkpoint.getLastTransactionId() == null) {
            TransactionDetail last = this.transactions.get(this.transactions.size() - 1);
            checkpoint.setLastTransactionId(last.getTransactionId());
            checkpoint.setLastTransactionDate(last.getTransactionDate());
        }
        return checkpoint;
    }

    private static SyncCheckpoint buildCheckpointFromRequest(ReportingPaymentTransactionRequest request) {
        SyncCheckpoint checkpoint = new SyncCheckpoint();
        if (request != null) {
            checkpoint.setTenantId(request.getTenantId());
            checkpoint.setTransactionDate(request.getTransactionDate());
            checkpoint.setLastTransactionId(request.getLastTransactionId());
            checkpoint.setLastTransactionDate(request.getLastTransactionDate());
            checkpoint.setLastSyncTimestamp(request.getLastSyncTimestamp());
            if (request.getSyncWindowMinutes() != null) {
                checkpoint.setSyncWindowMinutes(request.getSyncWindowMinutes());
            }
            if (request.getLookbackMinutes() != null) {
                checkpoint.setLookbackMinutes(request.getLookbackMinutes());
            }
            if (request.getMaxLagMinutes() != null) {
                checkpoint.setMaxLagMinutes(request.getMaxLagMinutes());
            }
        }
        return checkpoint;
    }

    private static String buildCheckpointToken(SyncCheckpoint checkpoint) {
        if (checkpoint == null) {
            return null;
        }
        CursorToken token = checkpoint.toCursorToken();
        return token.serialize();
    }

    private static String getQueryParams(Request request) {
        if (request == null) {
            return "";
        }

        String queryParams = "?conversationId=" + request.getConversationId();

        if (StringUtils.isNotBlank(request.getLocale())) {
            queryParams += "&locale=" + request.getLocale();
        }

        if (request instanceof ReportingPaymentTransactionRequest) {
            ReportingPaymentTransactionRequest r = (ReportingPaymentTransactionRequest) request;

            if (StringUtils.isNoneEmpty(r.getTransactionDate())) {
                queryParams += "&transactionDate=" + r.getTransactionDate();
            }

            SyncMode effectiveMode = r.resolveEffectiveSyncMode();

            if (effectiveMode == SyncMode.CLASSIC_PAGING) {
                if (r.getPage() != null) {
                    queryParams += "&page=" + r.getPage();
                }
            } else {
                queryParams += "&syncMode=" + effectiveMode.getValue();

                if (StringUtils.isNotBlank(r.getCursor())) {
                    queryParams += "&cursor=" + r.getCursor();
                }
                if (r.getLastTransactionId() != null) {
                    queryParams += "&lastTransactionId=" + r.getLastTransactionId();
                }
                if (StringUtils.isNotBlank(r.getLastTransactionDate())) {
                    queryParams += "&lastTransactionDate=" + r.getLastTransactionDate();
                }
                if (r.getLastSyncTimestamp() != null) {
                    queryParams += "&lastSyncTimestamp=" + r.getLastSyncTimestamp();
                }
                if (r.getPageSize() != null) {
                    queryParams += "&pageSize=" + r.getPageSize();
                }
                if (StringUtils.isNotBlank(r.getTenantId())) {
                    queryParams += "&tenantId=" + r.getTenantId();
                }
                if (r.getSyncWindowMinutes() != null) {
                    queryParams += "&syncWindowMinutes=" + r.getSyncWindowMinutes();
                }
                if (r.getLookbackMinutes() != null) {
                    queryParams += "&lookbackMinutes=" + r.getLookbackMinutes();
                }
                if (r.getMaxLagMinutes() != null) {
                    queryParams += "&maxLagMinutes=" + r.getMaxLagMinutes();
                }
                if (r.getEnableDriftCorrection() != null) {
                    queryParams += "&enableDriftCorrection=" + r.getEnableDriftCorrection();
                }
                if (r.getEnableLateArrivalCompensation() != null) {
                    queryParams += "&enableLateArrivalCompensation=" + r.getEnableLateArrivalCompensation();
                }
                if (r.getEnableDeduplication() != null) {
                    queryParams += "&enableDeduplication=" + r.getEnableDeduplication();
                }
                if (r.getPage() != null) {
                    queryParams += "&page=" + r.getPage();
                }
            }
        }
        return queryParams;
    }

    public List<TransactionDetail> getTransactions() {
        return transactions;
    }

    public void setTransactions(List<TransactionDetail> transactions) {
        this.transactions = transactions;
    }

    public Integer getCurrentPage() {
        return currentPage;
    }

    public void setCurrentPage(Integer currentPage) {
        this.currentPage = currentPage;
    }

    public Integer getTotalPageCount() {
        return totalPageCount;
    }

    public void setTotalPageCount(Integer totalPageCount) {
        this.totalPageCount = totalPageCount;
    }

    public String getNextCursor() {
        return nextCursor;
    }

    public void setNextCursor(String nextCursor) {
        this.nextCursor = nextCursor;
    }

    public Boolean getHasMore() {
        return hasMore;
    }

    public void setHasMore(Boolean hasMore) {
        this.hasMore = hasMore;
    }

    public Integer getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(Integer totalCount) {
        this.totalCount = totalCount;
    }

    public String getEffectiveSyncMode() {
        return effectiveSyncMode;
    }

    public void setEffectiveSyncMode(String effectiveSyncMode) {
        this.effectiveSyncMode = effectiveSyncMode;
    }

    public Long getDetectedClockDriftMillis() {
        return detectedClockDriftMillis;
    }

    public void setDetectedClockDriftMillis(Long detectedClockDriftMillis) {
        this.detectedClockDriftMillis = detectedClockDriftMillis;
    }

    public Integer getDuplicateRemovedCount() {
        return duplicateRemovedCount;
    }

    public void setDuplicateRemovedCount(Integer duplicateRemovedCount) {
        this.duplicateRemovedCount = duplicateRemovedCount;
    }

    public Integer getLateArrivalCount() {
        return lateArrivalCount;
    }

    public void setLateArrivalCount(Integer lateArrivalCount) {
        this.lateArrivalCount = lateArrivalCount;
    }

    public String getCheckpointToken() {
        return checkpointToken;
    }

    public void setCheckpointToken(String checkpointToken) {
        this.checkpointToken = checkpointToken;
    }

    @Override
    public String toString() {
        return ToStringBuilder.reflectionToString(this, ToStringStyle.MULTI_LINE_STYLE);
    }

}
