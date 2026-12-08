package ua.delivery.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Generic in-memory repository storing entities indexed by their unique string identity.
 *
 * @param <T> the type of entities managed by this repository
 */
public class GenericRepository<T> {
    private static final Logger log = LoggerFactory.getLogger(GenericRepository.class);

    private final String name;
    private final IdentityExtractor<T> extractor;
    private final Map<String, T> storage = new LinkedHashMap<>();

    public GenericRepository(String name, IdentityExtractor<T> extractor) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Repository name must not be null or blank");
        }
        if (extractor == null) {
            throw new IllegalArgumentException("IdentityExtractor must not be null");
        }
        this.name = name;
        this.extractor = extractor;
    }

    public String getName() {
        return name;
    }

    public void add(T item) {
        String id = validateAndExtractId(item);
        if (storage.containsKey(id)) {
            log.warn("Rejected duplicate identity '{}' in repository '{}'", id, name);
            throw new DuplicateIdentityException(name, id);
        }
        storage.put(id, item);
        log.info("Added item with identity '{}' to repository '{}'", id, name);
    }

    public boolean addIfAbsent(T item) {
        String id = validateAndExtractId(item);
        if (storage.containsKey(id)) {
            log.warn("Skipped duplicate identity '{}' in repository '{}' via addIfAbsent", id, name);
            return false;
        }
        storage.put(id, item);
        log.info("Added item with identity '{}' to repository '{}'", id, name);
        return true;
    }

    public void addAll(Collection<? extends T> items) {
        if (items == null) {
            throw new IllegalArgumentException("Items collection must not be null");
        }
        for (T item : items) {
            add(item);
        }
    }

    public boolean removeByIdentity(String identity) {
        if (identity == null || identity.isBlank()) {
            log.warn("Attempted to remove item with blank identity from repository '{}'", name);
            return false;
        }
        T removed = storage.remove(identity);
        if (removed != null) {
            log.info("Removed item with identity '{}' from repository '{}'", identity, name);
            return true;
        }
        log.warn("Item with identity '{}' not found for removal in repository '{}'", identity, name);
        return false;
    }

    public Optional<T> findByIdentity(String identity) {
        if (identity == null || identity.isBlank()) {
            log.warn("Searched for blank identity in repository '{}'", name);
            return Optional.empty();
        }
        T found = storage.get(identity);
        if (found == null) {
            log.warn("Item with identity '{}' not found in repository '{}'", identity, name);
            return Optional.empty();
        }
        return Optional.of(found);
    }

    public List<T> findAll() {
        return List.copyOf(storage.values());
    }

    public List<T> findAllSorted(Comparator<T> comparator) {
        Objects.requireNonNull(comparator, "Comparator must not be null");
        List<T> sorted = storage.values().stream()
                .sorted(comparator)
                .toList();
        log.info("Sorted {} items in repository '{}' using custom comparator", sorted.size(), name);
        return sorted;
    }

    public List<T> findAllSortedByIdentity(SortOrder order) {
        Objects.requireNonNull(order, "SortOrder must not be null");
        Comparator<Map.Entry<String, T>> keyComparator = (order == SortOrder.ASC)
                ? Map.Entry.comparingByKey()
                : Map.Entry.<String, T>comparingByKey().reversed();

        List<T> sorted = storage.entrySet().stream()
                .sorted(keyComparator)
                .map(Map.Entry::getValue)
                .toList();
        log.info("Sorted {} items in repository '{}' by identity ({})", sorted.size(), name, order);
        return sorted;
    }

    public Stream<T> stream() {
        return storage.values().stream();
    }

    public int size() {
        return storage.size();
    }

    private String validateAndExtractId(T item) {
        if (item == null) {
            throw new IllegalArgumentException("Item must not be null");
        }
        String id = extractor.identityOf(item);
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Extracted identity must not be null or blank");
        }
        return id;
    }
}
