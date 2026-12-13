package in.anobyt.dataservice.government;

import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.government.GovernmentImport.Outcome;
import in.anobyt.dataservice.government.GovernmentImport.SourceRun;
import in.anobyt.dataservice.government.GovernmentImport.Trigger;
import in.anobyt.dataservice.government.GovernmentRecordChange.Change;
import in.anobyt.dataservice.government.source.GovernmentSourceAdapter;
import in.anobyt.dataservice.government.source.SourceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.PropertyAccessorFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Copies jobs and results from the enabled sources. Safe to repeat: existing records are updated, never
 * duplicated, and nothing is deleted when a source fails or no longer lists a record.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GovernmentImportService {

    private static final Duration MAX_AGE = Duration.ofDays(365);
    private static final List<String> COMMON_FIELDS = List.of("title", "organization", "examinationName",
            "examCategory", "state", "officialNotificationUrl", "sourceName", "sourceUrl");
    private static final List<String> JOB_FIELDS = List.of("department", "qualification", "numberOfVacancies",
            "jobLocation", "jobType", "applicationStartDate", "applicationLastDate", "importantDates",
            "applicationFee", "ageLimit", "applicationUrl");
    private static final List<String> RESULT_FIELDS = List.of("examinationStage", "officialResultUrl");

    private final MongoTemplate mongo;
    private final List<GovernmentSourceAdapter> adapters;
    private final AtomicBoolean running = new AtomicBoolean();

    private enum Saved { ADDED, UPDATED, UNCHANGED }

    public GovernmentImport run(Trigger trigger) {
        if (!running.compareAndSet(false, true)) {
            throw ApiException.conflict("IMPORT_RUNNING", "An import is already running");
        }
        try {
            Instant startedAt = Instant.now();
            List<SourceRun> runs = new ArrayList<>();
            for (GovernmentSourceAdapter adapter : adapters) {
                GovernmentSource source = source(adapter);
                if (source.isEnabled()) {
                    runs.add(importFrom(adapter, source));
                }
            }
            long failed = runs.stream().filter(r -> r.status() == Outcome.FAILED).count();
            Outcome outcome = failed == 0 ? Outcome.SUCCESS : failed == runs.size() ? Outcome.FAILED : Outcome.PARTIAL;
            GovernmentImport result = mongo.insert(new GovernmentImport(null, trigger, startedAt, Instant.now(),
                    outcome, runs.stream().mapToInt(SourceRun::added).sum(),
                    runs.stream().mapToInt(SourceRun::updated).sum(),
                    runs.stream().mapToInt(SourceRun::unchanged).sum(), runs));
            log.info("Government import ({}): {}, {} added, {} updated, {} unchanged", trigger, outcome,
                    result.added(), result.updated(), result.unchanged());
            return result;
        } finally {
            running.set(false);
        }
    }

    public List<GovernmentSource> sources() {
        return adapters.stream().map(this::source).toList();
    }

    public GovernmentSource setEnabled(String id, boolean enabled) {
        GovernmentSourceAdapter adapter = adapters.stream().filter(a -> a.id().equals(id)).findFirst()
                .orElseThrow(() -> ApiException.notFound("NOT_FOUND", "Source not found"));
        GovernmentSource source = source(adapter);
        source.setEnabled(enabled);
        return mongo.save(source);
    }

    private GovernmentSource source(GovernmentSourceAdapter adapter) {
        GovernmentSource source = mongo.findById(adapter.id(), GovernmentSource.class);
        if (source == null) {
            source = new GovernmentSource();
            source.setId(adapter.id());
            source.setEnabled(adapter.enabledByDefault());
        }
        source.setName(adapter.name());
        source.setHomepage(adapter.homepage());
        return source;
    }

    private SourceRun importFrom(GovernmentSourceAdapter adapter, GovernmentSource source) {
        int[] counts = new int[Saved.values().length];
        int jobs = 0;
        int results = 0;
        String error = null;
        try {
            GovernmentSourceAdapter.Records found = adapter.fetch();
            jobs = found.jobs().size();
            results = found.results().size();
            if (jobs + results == 0) {
                throw new SourceException("No records found. The layout of the source may have changed.");
            }
            for (GovernmentJob job : found.jobs()) {
                counts[save(adapter, job, GovernmentJob.class, JOB_FIELDS).ordinal()]++;
            }
            for (GovernmentResult result : found.results()) {
                counts[save(adapter, result, GovernmentResult.class, RESULT_FIELDS).ordinal()]++;
            }
        } catch (SourceException e) {
            error = e.getMessage();
            log.error("Government source {} failed: {}", adapter.id(), error);
        } catch (RuntimeException e) {
            // One broken source must not stop the others.
            error = "Unexpected error: " + e.getClass().getSimpleName();
            log.error("Government source {} failed", adapter.id(), e);
        }
        source.setLastRunAt(Instant.now());
        source.setLastError(error);
        if (error == null) {
            source.setLastSuccessAt(source.getLastRunAt());
        }
        // Only the outcome is written, so switching the source off during a run is not undone.
        mongo.upsert(Query.query(Criteria.where("_id").is(source.getId())),
                new Update().set("name", source.getName()).set("homepage", source.getHomepage())
                        .set("lastRunAt", source.getLastRunAt()).set("lastSuccessAt", source.getLastSuccessAt())
                        .set("lastError", error).setOnInsert("enabled", source.isEnabled()),
                GovernmentSource.class);
        return new SourceRun(adapter.id(), error == null ? Outcome.SUCCESS : Outcome.FAILED, jobs, results,
                counts[Saved.ADDED.ordinal()], counts[Saved.UPDATED.ordinal()], counts[Saved.UNCHANGED.ordinal()],
                error);
    }

    private <T extends GovernmentRecord> Saved save(GovernmentSourceAdapter adapter, T incoming, Class<T> type,
                                                    List<String> typeFields) {
        Instant now = Instant.now();
        incoming.setSourceId(adapter.id());
        incoming.setSourceName(adapter.name());
        if (incoming.getSourceUrl() == null) {
            incoming.setSourceUrl(adapter.homepage());
        }
        if (incoming.getPublishedAt() != null) {
            incoming.setSortDate(incoming.getPublishedAt());
        }

        T existing = mongo.findOne(Query.query(Criteria.where("sourceId").is(incoming.getSourceId())
                .and("sourceKey").is(incoming.getSourceKey())), type);
        if (existing == null) {
            if (incoming.getSortDate() != null && incoming.getSortDate().isBefore(now.minus(MAX_AGE))) {
                return Saved.UNCHANGED;
            }
            incoming.setLastSeenAt(now);
            mongo.insert(incoming);
            return Saved.ADDED;
        }

        Map<String, Change> changes = existing.isManagedByAdmin() ? Map.of() : apply(existing, incoming, typeFields);
        if (changes.isEmpty()) {
            // Leaves updatedAt alone: the content did not change.
            Update seen = new Update().set("lastSeenAt", now);
            if (existing.getPublishedAt() == null && !existing.isManagedByAdmin()) {
                seen.set("sortDate", incoming.getSortDate());
            }
            mongo.updateFirst(Query.query(Criteria.where("_id").is(existing.getId())), seen, type.getAnnotation(
                            org.springframework.data.mongodb.core.mapping.Document.class).value());
            return Saved.UNCHANGED;
        }
        existing.setLastSeenAt(now);
        mongo.save(existing);
        mongo.insert(new GovernmentRecordChange(null, existing.getId(), type.getSimpleName(), now, changes));
        return Saved.UPDATED;
    }

    /** Copies new values. A value the source no longer gives is kept, and so is the first publication date. */
    private static Map<String, Change> apply(GovernmentRecord existing, GovernmentRecord incoming,
                                             List<String> typeFields) {
        Map<String, Change> changes = new LinkedHashMap<>();
        BeanWrapper to = PropertyAccessorFactory.forBeanPropertyAccess(existing);
        BeanWrapper from = PropertyAccessorFactory.forBeanPropertyAccess(incoming);
        List<String> fields = new ArrayList<>(COMMON_FIELDS);
        fields.addAll(typeFields);
        for (String field : fields) {
            Object value = from.getPropertyValue(field);
            Object old = to.getPropertyValue(field);
            if (value != null && !value.equals(old)) {
                to.setPropertyValue(field, value);
                changes.put(field, new Change(old, value));
            }
        }
        if (existing.getPublishedAt() == null && incoming.getPublishedAt() != null) {
            existing.setPublishedAt(incoming.getPublishedAt());
            existing.setSortDate(incoming.getPublishedAt());
            changes.put("publishedAt", new Change(null, incoming.getPublishedAt()));
        } else if (existing.getPublishedAt() == null) {
            existing.setSortDate(incoming.getSortDate());
        }
        return changes;
    }
}
