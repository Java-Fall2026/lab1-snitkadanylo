package ua.delivery.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.delivery.model.CargoType;
import ua.delivery.model.Shipment;
import ua.delivery.model.ShipmentStatus;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Domain repository for {@link Shipment} entities with domain-specific sorting,
 * Stream API search, grouping, and aggregation operations.
 */
public class ShipmentRepository extends GenericRepository<Shipment> {
    private static final Logger log = LoggerFactory.getLogger(ShipmentRepository.class);

    public ShipmentRepository() {
        super("Shipments", Shipment::getTrackingNumber);
    }

    // --- Domain sorting methods ---

    public List<Shipment> findAllSortedByStatusThenWeightDesc() {
        Comparator<Shipment> comparator = Comparator
                .comparing(Shipment::getStatus)
                .thenComparing(Comparator.comparingDouble(Shipment::getCargoWeightKg).reversed());
        return findAllSorted(comparator);
    }

    public List<Shipment> findAllSortedByDateThenWeight() {
        Comparator<Shipment> comparator = Comparator
                .comparing(Shipment::getCreationDate, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparingDouble(Shipment::getCargoWeightKg);
        return findAllSorted(comparator);
    }

    // --- Stream API search methods ---

    public List<Shipment> findBySenderNameSubstring(String query) {
        if (query == null || query.isBlank()) {
            log.warn("Search by blank sender name substring in repository '{}'", getName());
            return List.of();
        }
        String normalized = query.trim().toLowerCase(Locale.ROOT);
        List<Shipment> result = stream()
                .filter(s -> s.getSender().companyName().toLowerCase(Locale.ROOT).contains(normalized))
                .toList();
        logSearch("sender name substring '" + query + "'", result.size());
        return result;
    }

    public List<Shipment> findByCreationDateRange(LocalDate fromInclusive, LocalDate toInclusive) {
        Objects.requireNonNull(fromInclusive, "fromInclusive must not be null");
        Objects.requireNonNull(toInclusive, "toInclusive must not be null");
        if (fromInclusive.isAfter(toInclusive)) {
            throw new IllegalArgumentException("fromInclusive must not be after toInclusive");
        }
        List<Shipment> result = stream()
                .filter(s -> !s.getCreationDate().isBefore(fromInclusive)
                        && !s.getCreationDate().isAfter(toInclusive))
                .toList();
        logSearch("creationDate in [" + fromInclusive + ", " + toInclusive + "]", result.size());
        return result;
    }

    public List<Shipment> findByStatusAndMinWeight(ShipmentStatus status, double minWeightKg) {
        Objects.requireNonNull(status, "status must not be null");
        List<Shipment> result = stream()
                .filter(s -> s.getStatus() == status && s.getCargoWeightKg() >= minWeightKg)
                .toList();
        logSearch("status=" + status + " AND cargoWeightKg >= " + minWeightKg, result.size());
        return result;
    }

    public Optional<Shipment> findFirstByStatus(ShipmentStatus status) {
        Objects.requireNonNull(status, "status must not be null");
        Optional<Shipment> found = stream()
                .filter(s -> s.getStatus() == status)
                .findFirst();
        logSearch("first with status=" + status, found.isPresent() ? 1 : 0);
        return found;
    }

    // --- Grouping & aggregation ---

    public Map<ShipmentStatus, List<Shipment>> groupByStatus() {
        Map<ShipmentStatus, List<Shipment>> grouped = stream()
                .collect(Collectors.groupingBy(Shipment::getStatus));
        log.info("Grouped {} shipments into {} status groups", size(), grouped.size());
        return grouped;
    }

    public Map<CargoType, Double> averageWeightByCargoType() {
        Map<CargoType, Double> averages = stream()
                .collect(Collectors.groupingBy(
                        Shipment::getCargoType,
                        Collectors.averagingDouble(Shipment::getCargoWeightKg)
                ));
        log.info("Calculated average cargo weight across {} cargo types", averages.size());
        return averages;
    }

    public DoubleSummaryStatistics weightStatistics() {
        DoubleSummaryStatistics stats = stream()
                .mapToDouble(Shipment::getCargoWeightKg)
                .summaryStatistics();
        log.info("Computed shipment weight statistics in repository '{}': count={}, sum={}",
                getName(), stats.getCount(), stats.getSum());
        return stats;
    }

    private void logSearch(String criteria, int count) {
        if (count == 0) {
            log.warn("Search by {} in repository '{}' returned 0 items", criteria, getName());
        } else {
            log.info("Search by {} in repository '{}' found {} item(s)", criteria, getName(), count);
        }
    }
}