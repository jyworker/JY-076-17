package com.iyzipay.model.reporting;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

import java.io.Serializable;
import java.util.Base64;
import java.nio.charset.StandardCharsets;

public class CursorToken implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long lastTransactionId;
    private String lastTransactionDate;
    private Long lastSyncTimestamp;
    private Integer pageIndex;
    private String transactionDate;
    private String checksum;

    public CursorToken() {
    }

    public CursorToken(Long lastTransactionId, String lastTransactionDate, Long lastSyncTimestamp) {
        this.lastTransactionId = lastTransactionId;
        this.lastTransactionDate = lastTransactionDate;
        this.lastSyncTimestamp = lastSyncTimestamp;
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

    public Integer getPageIndex() {
        return pageIndex;
    }

    public void setPageIndex(Integer pageIndex) {
        this.pageIndex = pageIndex;
    }

    public String getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(String transactionDate) {
        this.transactionDate = transactionDate;
    }

    public String getChecksum() {
        return checksum;
    }

    public void setChecksum(String checksum) {
        this.checksum = checksum;
    }

    public String serialize() {
        StringBuilder sb = new StringBuilder();
        sb.append(lastTransactionId == null ? "" : lastTransactionId).append("|");
        sb.append(lastTransactionDate == null ? "" : lastTransactionDate).append("|");
        sb.append(lastSyncTimestamp == null ? "" : lastSyncTimestamp).append("|");
        sb.append(pageIndex == null ? "" : pageIndex).append("|");
        sb.append(transactionDate == null ? "" : transactionDate).append("|");
        sb.append(checksum == null ? "" : checksum);
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    public static CursorToken deserialize(String encoded) {
        if (encoded == null || encoded.isEmpty()) {
            return null;
        }
        try {
            String decoded = new String(
                    Base64.getUrlDecoder().decode(encoded),
                    StandardCharsets.UTF_8
            );
            String[] parts = decoded.split("\\|", -1);
            CursorToken token = new CursorToken();
            if (parts.length > 0 && !parts[0].isEmpty()) {
                token.setLastTransactionId(Long.parseLong(parts[0]));
            }
            if (parts.length > 1 && !parts[1].isEmpty()) {
                token.setLastTransactionDate(parts[1]);
            }
            if (parts.length > 2 && !parts[2].isEmpty()) {
                token.setLastSyncTimestamp(Long.parseLong(parts[2]));
            }
            if (parts.length > 3 && !parts[3].isEmpty()) {
                token.setPageIndex(Integer.parseInt(parts[3]));
            }
            if (parts.length > 4 && !parts[4].isEmpty()) {
                token.setTransactionDate(parts[4]);
            }
            if (parts.length > 5 && !parts[5].isEmpty()) {
                token.setChecksum(parts[5]);
            }
            return token;
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public String toString() {
        return ToStringBuilder.reflectionToString(this, ToStringStyle.MULTI_LINE_STYLE);
    }
}
