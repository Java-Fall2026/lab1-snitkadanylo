package ua.delivery;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.delivery.model.CargoType;
import ua.delivery.model.Client;
import ua.delivery.model.Shipment;
import ua.delivery.model.ShipmentStatus;
import ua.delivery.model.Vehicle;
import ua.delivery.repository.DuplicateIdentityException;
import ua.delivery.repository.GenericRepository;
import ua.delivery.util.VehicleCsvReader;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        // 1. Three repositories for different domain types (records + mutable class)
        GenericRepository<Vehicle> vehicleRepo =
                new GenericRepository<>("Vehicles", Vehicle::vinCode);
        GenericRepository<Client> clientRepo =
                new GenericRepository<>("Clients", Client::taxId);
        GenericRepository<Shipment> shipmentRepo =
                new GenericRepository<>("Shipments", Shipment::getTrackingNumber);

        System.out.println("=== 1. Наповнення репозиторію транспорту з CSV-файлу ===");
        List<Vehicle> csvVehicles = VehicleCsvReader.readFromFile(Path.of("data", "vehicles.csv"));
        for (Vehicle vehicle : csvVehicles) {
            try {
                vehicleRepo.add(vehicle);
            } catch (DuplicateIdentityException e) {
                System.out.println("Перехоплено дублікат під час імпорту CSV: " + e.getMessage());
            }
        }
        System.out.println("Унікальних авто у репозиторії: " + vehicleRepo.size());

        System.out.println("\n=== 2. Робота з репозиторієм клієнтів (add vs addIfAbsent) ===");
        Client c1 = Client.of("12345678", "ТОВ Нова Пошта Глобал", "+380501112233");
        Client c2 = Client.of("87654321", "ТОВ Карпати Логістик", "+380672223344");
        Client c1Duplicate = Client.of("12345678", "ТОВ Дублікат Клієнта", "+380993334455");

        clientRepo.add(c1);
        clientRepo.add(c2);

        try {
            clientRepo.add(c1Duplicate);
        } catch (DuplicateIdentityException e) {
            System.out.println("Метод add() кинув виключення: " + e.getMessage());
        }

        boolean addedDuplicate = clientRepo.addIfAbsent(c1Duplicate);
        System.out.println("Метод addIfAbsent() для дубліката повернув: " + addedDuplicate);

        System.out.println("\n=== 3. Пошук та видалення у репозиторії відправлень (змінюваний клас) ===");
        Shipment s1 = new Shipment("TRK-1001", c1, CargoType.STANDARD, 1200.0,
                LocalDate.now().minusDays(1), ShipmentStatus.REGISTERED);
        Shipment s2 = new Shipment("TRK-1002", c2, CargoType.FRAGILE, 450.0,
                LocalDate.now().minusDays(1), ShipmentStatus.REGISTERED);

        shipmentRepo.addAll(List.of(s1, s2));
        // Mutating non-identity field after adding to repository
        s1.setStatus(ShipmentStatus.IN_TRANSIT);

        System.out.println("Пошук TRK-1001: " + shipmentRepo.findByIdentity("TRK-1001").orElse(null));
        System.out.println("Пошук TRK-9999 (відсутній): " + shipmentRepo.findByIdentity("TRK-9999").isPresent());

        System.out.println("Видалення TRK-1002: " + shipmentRepo.removeByIdentity("TRK-1002"));
        System.out.println("Повторне видалення TRK-1002: " + shipmentRepo.removeByIdentity("TRK-1002"));
        System.out.println("Залишилось відправлень: " + shipmentRepo.size());

        System.out.println("\n=== 4. Демонстрація логування рівня ERROR при критичній помилці ===");
        try {
            shipmentRepo.addAll(null);
        } catch (IllegalArgumentException e) {
            log.error("Critical error while batch-adding shipments: {}", e.getMessage(), e);
            System.out.println("Оброблено критичну помилку: " + e.getMessage());
        }
    }
}