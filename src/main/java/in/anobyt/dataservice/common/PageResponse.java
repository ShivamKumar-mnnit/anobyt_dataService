package in.anobyt.dataservice.common;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import java.util.List;
import java.util.function.Function;

public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

    private static final int MAX_SIZE = 100;

    /** Runs the query for one page (size is capped at 100). */
    public static <T> PageResponse<T> find(MongoTemplate mongo, Query query, Class<T> type, int page, int size, Sort sort) {
        PageRequest request = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_SIZE), sort);
        long total = mongo.count(query, type);
        List<T> items = mongo.find(Query.of(query).with(request), type);
        Page<T> result = new PageImpl<>(items, request, total);
        return new PageResponse<>(items, result.getNumber(), result.getSize(), total, result.getTotalPages());
    }

    public <R> PageResponse<R> map(Function<T, R> mapper) {
        return new PageResponse<>(items.stream().map(mapper).toList(), page, size, totalItems, totalPages);
    }
}
