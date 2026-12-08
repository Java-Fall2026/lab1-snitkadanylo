package ua.delivery;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.delivery.model.CargoType;
import ua.delivery.model.Client;
import ua.delivery.model.Shipment;
import ua.delivery.model.ShipmentStatus;
import ua.delivery.model.Vehicle;
import ua.delivery.repository.ShipmentRepository;
import ua.delivery.repository.SortOrder;
import ua.delivery.repository.VehicleRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DomainRepositoriesLab5Test {

    @Test
    @DisplayName("Natural order via Collections.sort orders vehicles by VIN, model, and weight")
    void shouldSortVehiclesByNaturalOrder() {
        Vehicle vB = Vehicle.of("2T1BURHE0JC000002", "Mercedes", 18500.0);
        Vehicle vA = Vehicle.of("1HGCR2F83HA000001", "Volvo", 20000.0);
        List<Vehicle> list = new ArrayList<>(List.of(vB, vA));

        Collections.sort(list);

        assertEquals(List.of(vA, vB), list);
    }

    @Test
    @DisplayName("Multi-level comparator orders shipments by status and then weight descending")
    void shouldSortShipmentsWithMultiLevelComparator() {
        ShipmentRepository repo = new ShipmentRepository();
        Client client = Client.of("12345678", "Test Client", "+380501112233");
        Shipment sLow = new Shipment("TRK-1", client, CargoType.STANDARD, 300.0,
                LocalDate.now(), ShipmentStatus.IN_TRANSIT);
        Shipment sHigh = new Shipment("TRK-2", client, CargoType.STANDARD, 1500.0,
                LocalDate.now(), ShipmentStatus.IN_TRANSIT);
        Shipment sDelivered = new Shipment("TRK-3", client, CargoType.STANDARD, 2000.0,
                LocalDate.now(), ShipmentStatus.DELIVERED);
        repo.addAll(List.of(sLow, sHigh, sDelivered));

        List<Shipment> sorted = repo.findAllSortedByStatusThenWeightDesc();

        assertEquals(List.of(sHigh, sLow, sDelivered), sorted);
    }

    @Test
    @DisplayName("findAllSortedByIdentity returns mutually reversed lists for ASC and DESC")
    void shouldSortByIdentityAscAndDesc() {
        VehicleRepository repo = new VehicleRepository();
        Vehicle v1 = Vehicle.of("1HGCR2F83HA000001", "Volvo", 20000.0);
        Vehicle v2 = Vehicle.of("2T1BURHE0JC000002", "Mercedes", 18500.0);
        Vehicle v3 = Vehicle.of("3VWDX7AJ5BM000004", "MAN", 19500.0);
        repo.addAll(List.of(v2, v1, v3));

        List<Vehicle> asc = repo.findAllSortedByIdentity(SortOrder.ASC);
        List<Vehicle> desc = repo.findAllSortedByIdentity(SortOrder.DESC);

        assertEquals(List.of(v1, v2, v3), asc);
        assertEquals(List.of(v3, v2, v1), desc);
    }

    @Test
    @DisplayName("Fractional weight differences smaller than 1.0 are compared accurately")
    void shouldCompareFractionalWeightsLessThanOneAccurately() {
        VehicleRepository repo = new VehicleRepository();
        Vehicle lighter = Vehicle.of("1HGCR2F83HA000001", "Van A", 1500.2);
        Vehicle heavier = Vehicle.of("2T1BURHE0JC000002", "Van B", 1500.8);
        repo.addAll(List.of(lighter, heavier));

        List<Vehicle> sorted = repo.findAllSortedByMaxWeightDesc();

        assertEquals(List.of(heavier, lighter), sorted);
    }

    @Test
    @DisplayName("TreeSet with comparator inconsistent with equals treats equal-weight vehicles as duplicates")
    void shouldTreatDifferentVehiclesWithEqualWeightAsDuplicatesInTreeSet() {
        Vehicle v1 = Vehicle.of("1HGCR2F83HA000001", "Volvo FH16", 20000.0);
        Vehicle v2 = Vehicle.of("5NPEB4AC3CH000006", "Volvo FMX", 20000.0);
        Set<Vehicle> treeSet = new TreeSet<>(Comparator.comparingDouble(Vehicle::maxWeightKg));

        treeSet.add(v1);
        treeSet.add(v2);

        assertEquals(1, treeSet.size());
        assertTrue(treeSet.contains(v1));
    }

    @Test
    @DisplayName("Range search excludes out-of-bounds items and combined search requires both conditions")
    void shouldFilterByRangeAndCombinedCriteriaAccurately() {
        VehicleRepository repo = new VehicleRepository();
        Vehicle vMatch = Vehicle.of("1HGCR2F83HA000001", "Volvo FH16", 20000.0);
        Vehicle vTooLight = Vehicle.of("2T1BURHE0JC000002", "Volvo FL", 12000.0);
        Vehicle vWrongBrand = Vehicle.of("3VWDX7AJ5BM000004", "MAN TGX", 20000.0);
        repo.addAll(List.of(vMatch, vTooLight, vWrongBrand));

        List<Vehicle> inRange = repo.findByMaxWeightRange(18000.0, 21000.0);
        List<Vehicle> combined = repo.findTopHeavyByModelSubstring("Volvo", 18000.0, 5);

        assertEquals(List.of(vMatch, vWrongBrand), inRange);
        assertEquals(List.of(vMatch), combined);
    }

    @Test
    @DisplayName("Single-item search returns Optional.empty when no matches exist")
    void shouldReturnEmptyOptionalWhenNoSingleMatchFound() {
        VehicleRepository repo = new VehicleRepository();
        repo.add(Vehicle.of("1HGCR2F83HA000001", "Volvo FH16", 20000.0));

        Optional<Vehicle> result = repo.findFirstByModelExact("NonExistent Truck");

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("groupingBy returns expected group count and group sizes")
    void shouldGroupShipmentsByStatusWithExpectedSizes() {
        ShipmentRepository repo = new ShipmentRepository();
        Client client = Client.of("12345678", "Test Client", "+380501112233");
        repo.addAll(List.of(
                new Shipment("TRK-1", client, CargoType.STANDARD, 500.0, LocalDate.now(), ShipmentStatus.IN_TRANSIT),
                new Shipment("TRK-2", client, CargoType.FRAGILE, 300.0, LocalDate.now(), ShipmentStatus.IN_TRANSIT),
                new Shipment("TRK-3", client, CargoType.HAZARDOUS, 900.0, LocalDate.now(), ShipmentStatus.DELIVERED)
        ));

        Map<ShipmentStatus, List<Shipment>> grouped = repo.groupByStatus();

        assertEquals(2, grouped.size());
        assertEquals(2, grouped.get(ShipmentStatus.IN_TRANSIT).size());
        assertEquals(1, grouped.get(ShipmentStatus.DELIVERED).size());
    }

    @Test
    @DisplayName("Aggregation on empty repository does not throw and returns meaningful defaults")
    void shouldReturnMeaningfulDefaultsWhenAggregatingEmptyRepository() {
        VehicleRepository emptyVehicleRepo = new VehicleRepository();
        ShipmentRepository emptyShipmentRepo = new ShipmentRepository();

        double totalCapacity = emptyVehicleRepo.totalFleetCapacityKg();
        DoubleSummaryStatistics stats = emptyShipmentRepo.weightStatistics();

        assertEquals(0.0, totalCapacity);
        assertEquals(0L, stats.getCount());
        assertEquals(0.0, stats.getSum());
    }

    @Test
    @DisplayName("Reusing an already consumed stream throws IllegalStateException")
    void shouldThrowIllegalStateExceptionWhenReusingConsumedStream() {
        VehicleRepository repo = new VehicleRepository();
        repo.add(Vehicle.of("1HGCR2F83HA000001", "Volvo FH16", 20000.0));

        Stream<Vehicle> stream = repo.stream();
        assertEquals(1L, stream.count());

        assertThrows(IllegalStateException.class, stream::toList);
    }

    @Test
    @DisplayName("Date range search in ShipmentRepository includes boundaries and excludes outside dates")
    void shouldFilterShipmentsByCreationDateRange() {
        ShipmentRepository repo = new ShipmentRepository();
        Client client = Client.of("12345678", "Test Client", "+380501112233");
        LocalDate today = LocalDate.now();
        Shipment old = new Shipment("TRK-1", client, CargoType.STANDARD, 400.0,
                today.minusDays(10), ShipmentStatus.DELIVERED);
        Shipment recent = new Shipment("TRK-2", client, CargoType.STANDARD, 600.0,
                today.minusDays(2), ShipmentStatus.IN_TRANSIT);
        repo.addAll(List.of(old, recent));

        List<Shipment> found = repo.findByCreationDateRange(today.minusDays(3), today);

        assertEquals(List.of(recent), found);
    }
}