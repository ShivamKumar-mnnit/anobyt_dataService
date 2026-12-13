package in.anobyt.dataservice.common;

import io.swagger.v3.oas.annotations.Parameter;
import in.anobyt.dataservice.exception.ApiException;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * List / get / create / update / delete for admin-managed catalogue data (content, plans, tests, projects ...).
 * Subclasses live under /api/v1/admin/** which is restricted to administrators in SecurityConfig.
 * Fields that the server owns are READ_ONLY in JSON and restored in {@link #carryOver} on update.
 */
public abstract class AdminCrudController<T extends BaseDocument> {

    protected final MongoTemplate mongo;
    private final Class<T> type;

    protected AdminCrudController(MongoTemplate mongo, Class<T> type) {
        this.mongo = mongo;
        this.type = type;
    }

    /** Fields that can be filtered with ?field=value. */
    protected Set<String> filters() {
        return Set.of();
    }

    /** Fields searched by ?q=. */
    protected List<String> searchFields() {
        return List.of();
    }

    /** Limits which documents the caller can list, read, change and delete; null = all. */
    protected Criteria scope() {
        return null;
    }

    protected Sort defaultSort() {
        return Sort.by(Sort.Direction.DESC, "createdAt");
    }

    /** Extra business validation. {@code existing} is null on create. */
    protected void validate(T incoming, T existing) {
    }

    /** Copy server-managed fields from the stored document to the incoming one. */
    protected void carryOver(T existing, T incoming) {
    }

    protected void checkDelete(T existing) {
    }

    protected void afterChange(T saved) {
    }

    @GetMapping
    public PageResponse<T> list(@RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "20") int size,
                                @RequestParam(required = false) String q,
                                @Parameter(hidden = true) @RequestParam Map<String, String> params) {
        List<Criteria> all = new ArrayList<>();
        Criteria scope = scope();
        if (scope != null) {
            all.add(scope);
        }
        for (String field : filters()) {
            String value = params.get(field);
            if (value != null && !value.isBlank()) {
                Object typed = "true".equals(value) || "false".equals(value) ? Boolean.valueOf(value) : value;
                all.add(Criteria.where(field).is(typed));
            }
        }
        if (q != null && !q.isBlank() && !searchFields().isEmpty()) {
            Pattern pattern = Pattern.compile(Pattern.quote(q.strip()), Pattern.CASE_INSENSITIVE);
            all.add(new Criteria().orOperator(
                    searchFields().stream().map(f -> Criteria.where(f).regex(pattern)).toList()));
        }
        Query query = all.isEmpty() ? new Query() : Query.query(new Criteria().andOperator(all));
        return PageResponse.find(mongo, query, type, page, size, defaultSort());
    }

    @GetMapping("/{id}")
    public T get(@PathVariable String id) {
        return require(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public T create(@Valid @RequestBody T body) {
        validate(body, null);
        T saved = mongo.insert(body);
        afterChange(saved);
        return saved;
    }

    @PutMapping("/{id}")
    public T update(@PathVariable String id, @Valid @RequestBody T body) {
        T existing = require(id);
        body.setId(existing.getId());
        body.setVersion(existing.getVersion());
        body.setCreatedAt(existing.getCreatedAt());
        carryOver(existing, body);
        validate(body, existing);
        T saved = mongo.save(body);
        afterChange(saved);
        return saved;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        T existing = require(id);
        checkDelete(existing);
        mongo.remove(existing);
    }

    protected T require(String id) {
        Criteria scope = scope();
        T found = scope == null ? mongo.findById(id, type)
                : mongo.findOne(Query.query(new Criteria().andOperator(Criteria.where("id").is(id), scope)), type);
        if (found == null) {
            throw ApiException.notFound("NOT_FOUND", type.getSimpleName() + " not found");
        }
        return found;
    }
}
