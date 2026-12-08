package ua.delivery;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        VehicleRepository vehicleRepo = new VehicleRepository();
        ShipmentRepository shipmentRepo = new ShipmentRepository();

        System.out.println("=== 1. Наповнення доменних репозиторіїв ===");
        Vehicle v1 = Vehicle.of("3VWDX7AJ5BM000004", "MAN TGX", 19500.0);
        Vehicle v2 = Vehicle.of("1HGCR2F83HA000001", "Volvo FH16", 20000.0);
        Vehicle v3 = Vehicle.of("2T1BURHE0JC000002", "Mercedes-Benz Actros", 18500.0);
        Vehicle v4 = Vehicle.of("5NPEB4AC3CH000006", "Volvo FMX", 20000.0);
        vehicleRepo.addAll(List.of(v1, v2, v3, v4));

        Client c1 = Client.of("12345678", "ТОВ Нова Пошта Глобал", "+380501112233");
        Client c2 = Client.of("87654321", "ТОВ Карпати Логістик", "+380672223344");

        Shipment s1 = new Shipment("TRK-1003", c1, CargoType.STANDARD, 1200.0,
                LocalDate.now().minusDays(3), ShipmentStatus.DELIVERED);
        Shipment s2 = new Shipment("TRK-1001", c2, CargoType.FRAGILE, 450.0,
                LocalDate.now().minusDays(2), ShipmentStatus.IN_TRANSIT);
        Shipment s3 = new Shipment("TRK-1002", c1, CargoType.PERISHABLE, 2300.0,
                LocalDate.now().minusDays(1), ShipmentStatus.IN_TRANSIT);
        Shipment s4 = new Shipment("TRK-1004", c2, CargoType.HAZARDOUS, 800.0,
                LocalDate.now(), ShipmentStatus.REGISTERED);
        shipmentRepo.addAll(List.of(s1, s2, s3, s4));

        System.out.println("Завантажено авто: " + vehicleRepo.size() + ", відправлень: " + shipmentRepo.size());

        System.out.println("\n=== 2. Сортування за природним порядком та доменними критеріями ===");
        List<Vehicle> naturalVehicles = new ArrayList<>(vehicleRepo.findAll());
        Collections.sort(naturalVehicles);
        System.out.println("Природний порядок Vehicle (за VIN): " + naturalVehicles);

        System.out.println("Vehicle за спаданням вантажопідйомності: " + vehicleRepo.findAllSortedByMaxWeightDesc());
        System.out.println("Shipment за статусом та спаданням ваги (багаторівневе): "
                + shipmentRepo.findAllSortedByStatusThenWeightDesc());
        System.out.println("Shipment за ключем DESC: " + shipmentRepo.findAllSortedByIdentity(SortOrder.DESC));

        System.out.println("\n=== 3. TreeSet із компаратором, не узгодженим з equals ===");
        // Comparator compares only by maxWeightKg, ignoring vinCode and model
        Set<Vehicle> vehiclesByCapacityOnly = new TreeSet<>(Comparator.comparingDouble(Vehicle::maxWeightKg));
        vehiclesByCapacityOnly.add(v2); // Volvo FH16, 20000.0
        vehiclesByCapacityOnly.add(v4); // Volvo FMX, 20000.0 (different VIN & model, same capacity)
        vehiclesByCapacityOnly.add(v3); // Mercedes-Benz Actros, 18500.0
        System.out.println("Додано 3 різні машини (дві по 20000 кг), розмір TreeSet: " + vehiclesByCapacityOnly.size());
        System.out.println("Вміст TreeSet: " + vehiclesByCapacityOnly);

        System.out.println("\n=== 4. Пошук через Stream API та робота з Optional ===");
        System.out.println("Пошук авто за підрядком 'Volvo': " + vehicleRepo.findByModelSubstring("Volvo"));
        System.out.println("Пошук авто з вагою [18000..19600]: " + vehicleRepo.findByMaxWeightRange(18000, 19600));
        System.out.println("Топ-1 важке авто марки 'Volvo' (>= 19000): "
                + vehicleRepo.findTopHeavyByModelSubstring("Volvo", 19000, 1));
        System.out.println("Унікальні моделі авто: " + vehicleRepo.findDistinctModels());

        System.out.println("Відправлення клієнта 'Карпати': " + shipmentRepo.findBySenderNameSubstring("Карпати"));
        System.out.println("Відправлення за останні 2 дні: "
                + shipmentRepo.findByCreationDateRange(LocalDate.now().minusDays(2), LocalDate.now()));
        System.out.println("Відправлення IN_TRANSIT від 1000 кг: "
                + shipmentRepo.findByStatusAndMinWeight(ShipmentStatus.IN_TRANSIT, 1000.0));

        // Safe Optional handling without isPresent() + get()
        String missingModelMessage = vehicleRepo.findFirstByModelExact("Scania R500")
                .map(Vehicle::toString)
                .orElse("Модель 'Scania R500' не знайдено у репозиторії");
        System.out.println("Пошук відсутнього авто: " + missingModelMessage);

        shipmentRepo.findFirstByStatus(ShipmentStatus.RETURNED)
                .ifPresentOrElse(
                        s -> System.out.println("Знайдено повернене: " + s),
                        () -> System.out.println("Повернених відправлень немає (Optional.empty)")
                );

        System.out.println("\n=== 5. Групування та агрегація ===");
        System.out.println("Кількість авто за брендами: " + vehicleRepo.countByBrand());
        System.out.println("Загальна вантажопідйомність автопарку (reduce): "
                + vehicleRepo.totalFleetCapacityKg() + " кг");
        System.out.println("Відправлення за статусами: " + shipmentRepo.groupByStatus().keySet());
        System.out.println("Середня вага за типом вантажу: " + shipmentRepo.averageWeightByCargoType());

        DoubleSummaryStatistics stats = shipmentRepo.weightStatistics();
        System.out.printf("Статистика ваги відправлень: кількість=%d, сума=%.1f кг, макс=%.1f кг%n",
                stats.getCount(), stats.getSum(), stats.getMax());

        System.out.println("\n=== 6. Демонстрація одноразовості Stream ===");
        Stream<Vehicle> vehicleStream = vehicleRepo.stream();
        long count = vehicleStream.count();
        System.out.println("Перше споживання стріму успішне, елементів: " + count);
        try {
            vehicleStream.forEach(System.out::println);
        } catch (IllegalStateException e) {
            log.error("Attempted to reuse already consumed stream: {}", e.getMessage(), e);
            System.out.println("Повторне використання стріму кинуло IllegalStateException: " + e.getMessage());
        }
    }
}