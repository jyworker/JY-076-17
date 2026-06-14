package com.iyzipay.model.reporting;

import com.iyzipay.model.TransactionDetail;
import com.iyzipay.request.ReportingPaymentTransactionRequest;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

public class ReportingPaymentTransactionCursorTest {

    @Test
    public void should_serialize_and_deserialize_cursor_token() {
        CursorToken original = new CursorToken();
        original.setLastTransactionId(123456789L);
        original.setLastTransactionDate("2024-01-15 10:30:00");
        original.setLastSyncTimestamp(1705312200000L);
        original.setPageIndex(3);
        original.setTransactionDate("2024-01-15");
        original.setChecksum("abc123");

        String serialized = original.serialize();
        assertNotNull(serialized);
        assertFalse(serialized.isEmpty());

        CursorToken restored = CursorToken.deserialize(serialized);
        assertNotNull(restored);
        assertEquals(Long.valueOf(123456789L), restored.getLastTransactionId());
        assertEquals("2024-01-15 10:30:00", restored.getLastTransactionDate());
        assertEquals(Long.valueOf(1705312200000L), restored.getLastSyncTimestamp());
        assertEquals(Integer.valueOf(3), restored.getPageIndex());
        assertEquals("2024-01-15", restored.getTransactionDate());
        assertEquals("abc123", restored.getChecksum());
    }

    @Test
    public void should_deserialize_null_or_empty_cursor_as_null() {
        assertNull(CursorToken.deserialize(null));
        assertNull(CursorToken.deserialize(""));
    }

    @Test
    public void should_deserialize_invalid_cursor_gracefully() {
        assertNull(CursorToken.deserialize("not-valid-base64!!!"));
    }

    @Test
    public void should_resolve_sync_mode_correctly() {
        assertEquals(SyncMode.CLASSIC_PAGING, SyncMode.fromValue(null));
        assertEquals(SyncMode.CLASSIC_PAGING, SyncMode.fromValue(""));
        assertEquals(SyncMode.CLASSIC_PAGING, SyncMode.fromValue("CLASSIC_PAGING"));
        assertEquals(SyncMode.CURSOR_PAGING, SyncMode.fromValue("CURSOR_PAGING"));
        assertEquals(SyncMode.INCREMENTAL_SNAPSHOT, SyncMode.fromValue("INCREMENTAL_SNAPSHOT"));
        assertEquals(SyncMode.CURSOR_PAGING, SyncMode.fromValue("cursor_paging"));
        assertEquals(SyncMode.CLASSIC_PAGING, SyncMode.fromValue("UNKNOWN_MODE"));
    }

    @Test
    public void should_resolve_effective_sync_mode_in_request() {
        ReportingPaymentTransactionRequest request = new ReportingPaymentTransactionRequest();
        assertEquals(SyncMode.CLASSIC_PAGING, request.resolveEffectiveSyncMode());

        request.setCursor("some-cursor-token");
        assertEquals(SyncMode.CURSOR_PAGING, request.resolveEffectiveSyncMode());

        request = new ReportingPaymentTransactionRequest();
        request.setLastTransactionId(999L);
        assertEquals(SyncMode.INCREMENTAL_SNAPSHOT, request.resolveEffectiveSyncMode());

        request = new ReportingPaymentTransactionRequest();
        request.setLastSyncTimestamp(System.currentTimeMillis());
        assertEquals(SyncMode.INCREMENTAL_SNAPSHOT, request.resolveEffectiveSyncMode());

        request = new ReportingPaymentTransactionRequest();
        request.setSyncModeEnum(SyncMode.CURSOR_PAGING);
        assertEquals(SyncMode.CURSOR_PAGING, request.resolveEffectiveSyncMode());

        request = new ReportingPaymentTransactionRequest();
        request.setSyncModeEnum(SyncMode.INCREMENTAL_SNAPSHOT);
        request.setPage(1);
        assertEquals(SyncMode.INCREMENTAL_SNAPSHOT, request.resolveEffectiveSyncMode());
    }

    @Test
    public void should_build_transaction_key_for_deduplication() {
        ReportingTransactionProcessor processor = new ReportingTransactionProcessor();

        TransactionDetail d1 = new TransactionDetail();
        d1.setTransactionId(100L);
        String key1 = processor.buildTransactionKey(d1);
        assertNotNull(key1);
        assertEquals("100", key1);

        TransactionDetail d2 = new TransactionDetail();
        d2.setPaymentTxId(200L);
        d2.setTransactionDate("2024-01-15 10:00:00");
        d2.setConversationId("conv-123");
        String key2 = processor.buildTransactionKey(d2);
        assertNotNull(key2);
        assertTrue(key2.contains("200"));
        assertTrue(key2.contains("conv-123"));
    }

    @Test
    public void should_deduplicate_transactions_by_id() {
        ReportingTransactionProcessor processor = new ReportingTransactionProcessor();

        List<TransactionDetail> list = new ArrayList<>();

        TransactionDetail d1 = new TransactionDetail();
        d1.setTransactionId(1L);
        d1.setConversationId("c1");
        list.add(d1);

        TransactionDetail d2 = new TransactionDetail();
        d2.setTransactionId(2L);
        d2.setConversationId("c2");
        list.add(d2);

        TransactionDetail d1Dup = new TransactionDetail();
        d1Dup.setTransactionId(1L);
        d1Dup.setConversationId("c1-dup-should-be-removed");
        list.add(d1Dup);

        TransactionDetail d3 = new TransactionDetail();
        d3.setTransactionId(3L);
        list.add(d3);

        List<TransactionDetail> result = processor.deduplicate(list);
        assertEquals(3, result.size());
        assertEquals(Long.valueOf(1L), result.get(0).getTransactionId());
        assertEquals(Long.valueOf(2L), result.get(1).getTransactionId());
        assertEquals(Long.valueOf(3L), result.get(2).getTransactionId());
        assertEquals(3, processor.getProcessedCount());
    }

    @Test
    public void should_detect_duplicate_correctly() {
        ReportingTransactionProcessor processor = new ReportingTransactionProcessor();

        TransactionDetail d1 = new TransactionDetail();
        d1.setTransactionId(100L);

        assertFalse(processor.isDuplicate(d1));
        assertTrue(processor.markProcessed(d1));
        assertTrue(processor.isDuplicate(d1));
        assertFalse(processor.markProcessed(d1));
    }

    @Test
    public void should_advance_cursor_based_on_max_transaction_id() {
        ReportingTransactionProcessor processor = new ReportingTransactionProcessor();
        SyncCheckpoint checkpoint = new SyncCheckpoint();
        checkpoint.setTenantId("tenant-1");
        checkpoint.setTransactionDate("2024-01-15");
        checkpoint.setLastTransactionId(50L);

        List<TransactionDetail> batch = new ArrayList<>();
        TransactionDetail a = new TransactionDetail();
        a.setTransactionId(60L);
        a.setTransactionDate("2024-01-15 10:00:00");
        batch.add(a);

        TransactionDetail b = new TransactionDetail();
        b.setTransactionId(70L);
        b.setTransactionDate("2024-01-15 10:05:00");
        batch.add(b);

        TransactionDetail c = new TransactionDetail();
        c.setTransactionId(65L);
        c.setTransactionDate("2024-01-15 10:02:00");
        batch.add(c);

        CursorToken next = processor.advanceCursor(batch, checkpoint);
        assertNotNull(next);
        assertEquals(Long.valueOf(70L), next.getLastTransactionId());
        assertEquals("2024-01-15 10:05:00", next.getLastTransactionDate());
        assertEquals("2024-01-15", next.getTransactionDate());
        assertNotNull(next.getLastSyncTimestamp());
    }

    @Test
    public void should_advance_cursor_with_empty_batch() {
        ReportingTransactionProcessor processor = new ReportingTransactionProcessor();
        SyncCheckpoint checkpoint = new SyncCheckpoint();
        checkpoint.setTransactionDate("2024-01-15");
        checkpoint.setLastTransactionId(42L);
        checkpoint.setLastTransactionDate("2024-01-15 09:00:00");

        CursorToken next = processor.advanceCursor(new ArrayList<>(), checkpoint);
        assertNotNull(next);
        assertEquals(Long.valueOf(42L), next.getLastTransactionId());
        assertEquals("2024-01-15 09:00:00", next.getLastTransactionDate());
        assertNotNull(next.getLastSyncTimestamp());
    }

    @Test
    public void should_advance_checkpoint_and_preserve_tenant_config() {
        ReportingTransactionProcessor processor = new ReportingTransactionProcessor();
        TenantSyncWindowConfig config = TenantSyncWindowConfig.forTenant("tenant-advance");
        config.setSyncWindowMinutes(60);
        config.setLookbackMinutes(10);
        config.setMaxLagMinutes(30);
        TenantSyncWindowConfig.registerTenantConfig(config);

        SyncCheckpoint prev = new SyncCheckpoint();
        prev.setTenantId("tenant-advance");
        prev.setTransactionDate("2024-02-01");
        prev.setLastTransactionId(100L);
        prev.setSyncWindowMinutes(60);
        prev.setLookbackMinutes(10);
        prev.setMaxLagMinutes(30);

        List<TransactionDetail> batch = new ArrayList<>();
        TransactionDetail d = new TransactionDetail();
        d.setTransactionId(150L);
        d.setTransactionDate("2024-02-01 12:00:00");
        batch.add(d);

        SyncCheckpoint next = processor.advanceCheckpoint(batch, prev, config);
        assertNotNull(next);
        assertEquals("tenant-advance", next.getTenantId());
        assertEquals("2024-02-01", next.getTransactionDate());
        assertEquals(Long.valueOf(150L), next.getLastTransactionId());
        assertEquals("2024-02-01 12:00:00", next.getLastTransactionDate());
        assertEquals(Integer.valueOf(60), next.getSyncWindowMinutes());
        assertEquals(Integer.valueOf(10), next.getLookbackMinutes());
        assertEquals(Integer.valueOf(30), next.getMaxLagMinutes());
        assertNotNull(next.getLastSyncTimestamp());
        assertNotNull(next.getLastSuccessfulSyncTimestamp());
        assertEquals(Integer.valueOf(0), next.getRetries());

        TenantSyncWindowConfig.clearTenantConfig("tenant-advance");
    }

    @Test
    public void should_apply_checkpoint_to_request() {
        SyncCheckpoint checkpoint = new SyncCheckpoint();
        checkpoint.setTenantId("tenant-resume");
        checkpoint.setTransactionDate("2024-03-01");
        checkpoint.setLastTransactionId(9999L);
        checkpoint.setLastTransactionDate("2024-03-01 23:59:59");
        checkpoint.setLastSyncTimestamp(1709337599000L);
        checkpoint.setSyncWindowMinutes(120);
        checkpoint.setLookbackMinutes(15);
        checkpoint.setMaxLagMinutes(45);

        ReportingPaymentTransactionRequest request = new ReportingPaymentTransactionRequest();
        request.applyCheckpoint(checkpoint);

        assertEquals("tenant-resume", request.getTenantId());
        assertEquals("2024-03-01", request.getTransactionDate());
        assertEquals(Long.valueOf(9999L), request.getLastTransactionId());
        assertEquals("2024-03-01 23:59:59", request.getLastTransactionDate());
        assertEquals(Long.valueOf(1709337599000L), request.getLastSyncTimestamp());
        assertEquals(Integer.valueOf(120), request.getSyncWindowMinutes());
        assertEquals(Integer.valueOf(15), request.getLookbackMinutes());
        assertEquals(Integer.valueOf(45), request.getMaxLagMinutes());
    }

    @Test
    public void should_apply_tenant_config_to_request() {
        TenantSyncWindowConfig config = new TenantSyncWindowConfig("tenant-config-test");
        config.setPageSize(250);
        config.setSyncWindowMinutes(480);
        config.setLookbackMinutes(20);
        config.setMaxLagMinutes(90);
        config.setEnableDriftCorrection(false);
        config.setEnableLateArrivalCompensation(false);
        config.setEnableDeduplication(false);

        ReportingPaymentTransactionRequest request = new ReportingPaymentTransactionRequest();
        request.applyTenantConfig(config);

        assertEquals("tenant-config-test", request.getTenantId());
        assertEquals(Integer.valueOf(250), request.getPageSize());
        assertEquals(Integer.valueOf(480), request.getSyncWindowMinutes());
        assertEquals(Integer.valueOf(20), request.getLookbackMinutes());
        assertEquals(Integer.valueOf(90), request.getMaxLagMinutes());
        assertEquals(Boolean.FALSE, request.getEnableDriftCorrection());
        assertEquals(Boolean.FALSE, request.getEnableLateArrivalCompensation());
        assertEquals(Boolean.FALSE, request.getEnableDeduplication());
    }

    @Test
    public void should_not_override_explicit_values_when_applying_tenant_config() {
        ReportingPaymentTransactionRequest request = new ReportingPaymentTransactionRequest();
        request.setPageSize(500);
        request.setSyncWindowMinutes(999);
        request.setLookbackMinutes(99);
        request.setEnableDriftCorrection(true);

        TenantSyncWindowConfig config = new TenantSyncWindowConfig();
        config.setPageSize(100);
        config.setSyncWindowMinutes(1000);
        config.setLookbackMinutes(50);
        config.setEnableDriftCorrection(false);

        request.applyTenantConfig(config);

        assertEquals(Integer.valueOf(500), request.getPageSize());
        assertEquals(Integer.valueOf(999), request.getSyncWindowMinutes());
        assertEquals(Integer.valueOf(99), request.getLookbackMinutes());
        assertEquals(Boolean.TRUE, request.getEnableDriftCorrection());
    }

    @Test
    public void should_manage_tenant_config_cache() {
        TenantSyncWindowConfig.clearAll();

        TenantSyncWindowConfig config1 = TenantSyncWindowConfig.forTenant("tenant-A");
        config1.setSyncWindowMinutes(60);
        TenantSyncWindowConfig.registerTenantConfig(config1);

        TenantSyncWindowConfig fetched = TenantSyncWindowConfig.forTenant("tenant-A");
        assertEquals(Integer.valueOf(60), fetched.getSyncWindowMinutes());

        TenantSyncWindowConfig.updateTenantConfig("tenant-B", 120, 8, 200);
        TenantSyncWindowConfig configB = TenantSyncWindowConfig.forTenant("tenant-B");
        assertEquals(Integer.valueOf(120), configB.getSyncWindowMinutes());
        assertEquals(Integer.valueOf(8), configB.getLookbackMinutes());
        assertEquals(Integer.valueOf(200), configB.getPageSize());

        TenantSyncWindowConfig.clearTenantConfig("tenant-A");
        TenantSyncWindowConfig clearedA = TenantSyncWindowConfig.forTenant("tenant-A");
        assertEquals(Integer.valueOf(1440), clearedA.getSyncWindowMinutes());

        TenantSyncWindowConfig.clearAll();
    }

    @Test
    public void should_default_config_have_sane_values() {
        TenantSyncWindowConfig def = TenantSyncWindowConfig.getDefault();
        assertNotNull(def);
        assertEquals(Integer.valueOf(1440), def.getSyncWindowMinutes());
        assertEquals(Integer.valueOf(5), def.getLookbackMinutes());
        assertEquals(Integer.valueOf(60), def.getMaxLagMinutes());
        assertEquals(Integer.valueOf(100), def.getPageSize());
        assertEquals(Integer.valueOf(3), def.getMaxRetries());
        assertEquals(Boolean.TRUE, def.getEnableDriftCorrection());
        assertEquals(Boolean.TRUE, def.getEnableLateArrivalCompensation());
        assertEquals(Boolean.TRUE, def.getEnableDeduplication());
    }

    @Test
    public void should_set_cursor_token_and_restore_values() {
        CursorToken token = new CursorToken(888L, "2024-05-05 08:00:00", 1714905600000L);
        token.setTransactionDate("2024-05-05");

        ReportingPaymentTransactionRequest request = new ReportingPaymentTransactionRequest();
        request.setCursorToken(token);

        assertNotNull(request.getCursor());
        assertFalse(request.getCursor().isEmpty());

        CursorToken restored = request.getCursorToken();
        assertNotNull(restored);
        assertEquals(Long.valueOf(888L), restored.getLastTransactionId());
        assertEquals("2024-05-05 08:00:00", restored.getLastTransactionDate());
        assertEquals(Long.valueOf(1714905600000L), restored.getLastSyncTimestamp());
        assertEquals("2024-05-05", restored.getTransactionDate());
    }

    @Test
    public void should_build_cursor_token_from_primitive_fields_when_no_cursor_string() {
        ReportingPaymentTransactionRequest request = new ReportingPaymentTransactionRequest();
        request.setLastTransactionId(777L);
        request.setLastTransactionDate("2024-06-01 12:00:00");
        request.setLastSyncTimestamp(1717243200000L);
        request.setTransactionDate("2024-06-01");

        CursorToken token = request.getCursorToken();
        assertNotNull(token);
        assertEquals(Long.valueOf(777L), token.getLastTransactionId());
        assertEquals("2024-06-01 12:00:00", token.getLastTransactionDate());
        assertEquals(Long.valueOf(1717243200000L), token.getLastSyncTimestamp());
        assertEquals("2024-06-01", token.getTransactionDate());
    }

    @Test
    public void should_convert_between_checkpoint_and_cursor_token() {
        SyncCheckpoint checkpoint = new SyncCheckpoint();
        checkpoint.setTenantId("tenant-convert");
        checkpoint.setTransactionDate("2024-07-01");
        checkpoint.setLastTransactionId(555L);
        checkpoint.setLastTransactionDate("2024-07-01 15:30:00");
        checkpoint.setLastSyncTimestamp(1719847800000L);

        CursorToken token = checkpoint.toCursorToken();
        assertNotNull(token);
        assertEquals(Long.valueOf(555L), token.getLastTransactionId());
        assertEquals("2024-07-01 15:30:00", token.getLastTransactionDate());
        assertEquals(Long.valueOf(1719847800000L), token.getLastSyncTimestamp());
        assertEquals("2024-07-01", token.getTransactionDate());

        SyncCheckpoint restored = SyncCheckpoint.fromCursorToken(token, "tenant-convert");
        assertNotNull(restored);
        assertEquals("tenant-convert", restored.getTenantId());
        assertEquals(Long.valueOf(555L), restored.getLastTransactionId());
        assertEquals("2024-07-01 15:30:00", restored.getLastTransactionDate());
        assertEquals(Long.valueOf(1719847800000L), restored.getLastSyncTimestamp());
        assertEquals("2024-07-01", restored.getTransactionDate());
    }

    @Test
    public void should_process_full_pipeline_without_errors() {
        ReportingTransactionProcessor processor = new ReportingTransactionProcessor();

        SyncCheckpoint checkpoint = new SyncCheckpoint();
        checkpoint.setTenantId("pipeline-test");
        checkpoint.setLookbackMinutes(5);

        TenantSyncWindowConfig config = TenantSyncWindowConfig.getDefault();

        List<TransactionDetail> batch = new ArrayList<>();
        for (long i = 1; i <= 5; i++) {
            TransactionDetail d = new TransactionDetail();
            d.setTransactionId(i);
            d.setTransactionDate("2024-08-01 10:0" + i + ":00");
            batch.add(d);
        }

        TransactionDetail dup = new TransactionDetail();
        dup.setTransactionId(3L);
        dup.setTransactionDate("2024-08-01 10:03:00");
        batch.add(dup);

        List<TransactionDetail> result = processor.processFullPipeline(batch, checkpoint, config);
        assertEquals(5, result.size());
    }

    @Test
    public void should_reset_processor_state() {
        ReportingTransactionProcessor processor = new ReportingTransactionProcessor();
        TransactionDetail d = new TransactionDetail();
        d.setTransactionId(42L);
        processor.markProcessed(d);
        assertTrue(processor.isDuplicate(d));
        assertNotEquals(0, processor.getProcessedCount());

        processor.reset();
        assertEquals(0, processor.getProcessedCount());
        assertEquals(Long.valueOf(0L), processor.getDetectedClockDriftMillis());
        assertFalse(processor.isDuplicate(d));
    }

    @Test
    public void should_evict_when_cache_exceeds_max_size() {
        int maxSize = 10;
        ReportingTransactionProcessor processor = new ReportingTransactionProcessor(maxSize);
        for (long i = 1; i <= 25; i++) {
            TransactionDetail d = new TransactionDetail();
            d.setTransactionId(i);
            processor.markProcessed(d);
        }
        assertTrue(processor.getProcessedCount() <= maxSize);
    }
}
