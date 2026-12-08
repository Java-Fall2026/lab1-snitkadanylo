package ua.delivery.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.delivery.model.Vehicle;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Domain repository for {@link Vehicle} entities with domain-specific sorting,
 * Stream API search, grouping, and aggregation operations.
 */
public class VehicleRepository extends GenericRepository<Vehicle> {
    private static final Logger log = LoggerFactory.getLogger(VehicleRepository.class);

    public VehicleRepository() {
        super("Vehicles", Vehicle::vinCode);
    }

    // --- Domain sorting methods ---

    public List<Vehicle> findAllSortedByMaxWeightDesc() {
        return findAllSorted(Comparator.comparingDouble(Vehicle::maxWeightKg).reversed());
    }

    public List<Vehicle> findAllSortedByModelThenWeight() {
        Comparator<Vehicle> comparator = Comparator
                .comparing(Vehicle::model, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                .thenComparingDouble(Vehicle::maxWeightKg);
        return findAllSorted(comparator);
    }

    // --- Stream API search methods ---

    public List<Vehicle> findByModelSubstring(String query) {
        if (query == null || query.isBlank()) {
            log.warn("Search by blank model substring in repository '{}'", getName());
            return List.of();
        }
        String normalized = query.trim().toLowerCase(Locale.ROOT);
        List<Vehicle> result = stream()
                .filter(v -> v.model().toLowerCase(Locale.ROOT).contains(normalized))
                .toList();
        logSearch("model substring '" + query + "'", result.size());
        return result;
    }

    public List<Vehicle> findByMaxWeightRange(double minWeightKg, double maxWeightKg) {
        if (minWeightKg > maxWeightKg) {
            throw new IllegalArgumentException("minWeightKg must not exceed maxWeightKg");
        }
        List<Vehicle> result = stream()
                .filter(v -> v.maxWeightKg() >= minWeightKg && v.maxWeightKg() <= maxWeightKg)
                .toList();
        logSearch("maxWeightKg in [" + minWeightKg + ", " + maxWeightKg + "]", result.size());
        return result;
    }

    public List<Vehicle> findTopHeavyByModelSubstring(String query, double minWeightKg, int limit) {
        if (query == null || query.isBlank() || limit <= 0) {
            log.warn("Invalid parameters for combined search in repository '{}'", getName());
            return List.of();
        }
        String normalized = query.trim().toLowerCase(Locale.ROOT);
        List<Vehicle> result = stream()
                .filter(v -> v.model().toLowerCase(Locale.ROOT).contains(normalized))
                .filter(v -> v.maxWeightKg() >= minWeightKg)
                .sorted(Comparator.comparingDouble(Vehicle::maxWeightKg).reversed())
                .limit(limit)
                .toList();
        logSearch("model '" + query + "' AND maxWeightKg >= " + minWeightKg + " (limit " + limit + ")", result.size());
        return result;
    }

    public Optional<Vehicle> findFirstByModelExact(String exactModel) {
        if (exactModel == null || exactModel.isBlank()) {
            log.warn("Search by blank exact model in repository '{}'", getName());
            return Optional.empty();
        }
        Optional<Vehicle> found = stream()
                .filter(v -> v.model().equalsIgnoreCase(exactModel.trim()))
                .findFirst();
        logSearch("exact model '" + exactModel + "'", found.isPresent() ? 1 : 0);
        return found;
    }

    public List<String> findDistinctModels() {
        List<String> models = stream()
                .map(Vehicle::model)
                .distinct()
                .sorted()
                .toList();
        log.info("Extracted {} distinct vehicle models from repository '{}'", models.size(), getName());
        return models;
    }

    // --- Grouping & aggregation ---

    public Map<String, List<Vehicle>> groupByBrand() {
        Map<String, List<Vehicle>> grouped = stream()
                .collect(Collectors.groupingBy(VehicleRepository::extractBrand));
        log.info("Grouped {} vehicles into {} brand groups", size(), grouped.size());
        return grouped;
    }

    public Map<String, Long> countByBrand() {
        Map<String, Long> counts = stream()
                .collect(Collectors.groupingBy(VehicleRepository::extractBrand, Collectors.counting()));
        log.info("Counted vehicles across {} brands", counts.size());
        return counts;
    }

    public double totalFleetCapacityKg() {
        double total = stream()
                .map(Vehicle::maxWeightKg)
                .reduce(0.0, Double::sum);
        log.info("Calculated total fleet capacity in repository '{}': {} kg", getName(), total);
        return total;
    }

    private static String extractBrand(Vehicle vehicle) {
        Objects.requireNonNull(vehicle);
        String[] parts = vehicle.model().trim().split("\\s+");
        return parts.length > 0 ? parts[0] : vehicle.model();
    }

    private void logSearch(String criteria, int count) {
        if (count == 0) {
            log.warn("Search by {} in repository '{}' returned 0 items", criteria, getName());
        } else {
            log.info("Search by {} in repository '{}' found {} item(s)", criteria, getName(), count);
        }
    }
}