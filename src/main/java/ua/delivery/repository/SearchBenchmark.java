package ua.delivery.repository;

import ua.delivery.model.Vehicle;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Benchmark comparing O(1) Map lookup in GenericRepository against O(n) linear search in List.
 */
public class SearchBenchmark {

    private static final int ITEMS_COUNT = 100_000;
    private static final int WARMUP_RUNS = 20;
    private static final int MEASURE_RUNS = 25;

    public static void main(String[] args) {
        IdentityExtractor<Vehicle> extractor = Vehicle::vinCode;
        GenericRepository<Vehicle> repository = new GenericRepository<>("BenchmarkVehicles", extractor);

        for (int i = 0; i < ITEMS_COUNT; i++) {
            String vin = String.format("1HGCM82633A%06d", i);
            repository.add(Vehicle.of(vin, "Truck-" + i, 15000.0 + (i % 5000)));
        }

        // Obtain the snapshot list once before measurements so copying time is excluded
        List<Vehicle> listSnapshot = repository.findAll();

        String firstId = String.format("1HGCM82633A%06d", 0);
        String lastId = String.format("1HGCM82633A%06d", ITEMS_COUNT - 1);
        String missingId = "9ZZCM82633A999999";

        // JVM warmup
        for (int i = 0; i < WARMUP_RUNS; i++) {
            repository.findByIdentity(firstId);
            repository.findByIdentity(lastId);
            repository.findByIdentity(missingId);
            linearSearch(listSnapshot, firstId, extractor);
            linearSearch(listSnapshot, lastId, extractor);
            linearSearch(listSnapshot, missingId, extractor);
        }

        long mapFirst = measureMedian(() -> repository.findByIdentity(firstId));
        long listFirst = measureMedian(() -> linearSearch(listSnapshot, firstId, extractor));

        long mapLast = measureMedian(() -> repository.findByIdentity(lastId));
        long listLast = measureMedian(() -> linearSearch(listSnapshot, lastId, extractor));

        long mapMissing = measureMedian(() -> repository.findByIdentity(missingId));
        long listMissing = measureMedian(() -> linearSearch(listSnapshot, missingId, extractor));

        System.out.println("=== Результати порівняння пошуку (100 000 елементів, медіана з " + MEASURE_RUNS + " прогонів) ===");
        System.out.printf("%-22s | %-15s | %-15s%n", "Сценарій", "Map (нс)", "List (нс)");
        System.out.println("-----------------------------------------------------------");
        System.out.printf("%-22s | %-15d | %-15d%n", "Перший елемент", mapFirst, listFirst);
        System.out.printf("%-22s | %-15d | %-15d%n", "Останній елемент", mapLast, listLast);
        System.out.printf("%-22s | %-15d | %-15d%n", "Відсутній елемент", mapMissing, listMissing);
    }

    private static long measureMedian(Runnable action) {
        long[] times = new long[MEASURE_RUNS];
        for (int i = 0; i < MEASURE_RUNS; i++) {
            long start = System.nanoTime();
            action.run();
            times[i] = System.nanoTime() - start;
        }
        Arrays.sort(times);
        return times[MEASURE_RUNS / 2];
    }

    private static <E> Optional<E> linearSearch(
            List<E> items, String identity, IdentityExtractor<E> extractor) {
        for (E item : items) {
            if (identity.equals(extractor.identityOf(item))) {
                return Optional.of(item);
            }
        }
        return Optional.empty();
    }
}