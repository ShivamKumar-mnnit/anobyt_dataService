package in.anobyt.dataservice.government;

import in.anobyt.dataservice.exception.ApiException;

import java.time.Instant;
import java.util.UUID;

/** Rules for records that an administrator creates or changes. */
final class AdminRecords {

    static final String MANUAL = "manual";

    private AdminRecords() {
    }

    static void prepare(GovernmentRecord incoming, GovernmentRecord existing) {
        incoming.setManagedByAdmin(true);
        incoming.setSourceId(existing == null ? MANUAL : existing.getSourceId());
        incoming.setSourceKey(existing == null ? UUID.randomUUID().toString() : existing.getSourceKey());
        incoming.setLastSeenAt(existing == null ? null : existing.getLastSeenAt());
        if (incoming.getStatus() == null) {
            incoming.setStatus(GovernmentRecord.Status.ACTIVE);
        }
        Instant fallback = existing == null ? Instant.now() : existing.getSortDate();
        incoming.setSortDate(incoming.getPublishedAt() == null ? fallback : incoming.getPublishedAt());
        incoming.setOfficialNotificationUrl(link("officialNotificationUrl", incoming.getOfficialNotificationUrl()));
        if (existing == null || !java.util.Objects.equals(existing.getSourceUrl(), incoming.getSourceUrl())) {
            incoming.setSourceUrl(link("sourceUrl", incoming.getSourceUrl()));
        }
    }

    static String link(String field, String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        String clean = OfficialUrls.clean(url);
        if (clean == null) {
            throw ApiException.badRequest("UNTRUSTED_LINK",
                    field + " must be a link to an official website (for example .gov.in, .nic.in or .bank.in)");
        }
        return clean;
    }
}
