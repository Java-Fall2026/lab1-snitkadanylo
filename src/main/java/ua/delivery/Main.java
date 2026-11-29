package ua.delivery;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.delivery.model.CargoType;
import ua.delivery.model.Client;
import ua.delivery.model.Shipment;
import ua.delivery.model.ShipmentStatus;
import ua.delivery.model.Vehicle;
import ua.delivery.util.VehicleCsvReader;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        System.out.println("=== 1. \u0427\u0438\u0442\u0430\u043d\u043d\u044f CSV-\u0444\u0430\u0439\u043b\u0443 \u0437 \u043a\u043e\u0440\u0435\u043a\u0442\u043d\u0438\u043c\u0438 \u0439 \u043d\u0435\u043a\u043e\u0440\u0435\u043a\u0442\u043d\u0438\u043c\u0438 \u0440\u044f\u0434\u043a\u0430\u043c\u0438 ===");
        List<Vehicle> loadedVehicles = VehicleCsvReader.readFromFile(Path.of("data/vehicles.csv"));
        System.out.println("\u0423\u0441\u043f\u0456\u0448\u043d\u043e \u0437\u0430\u0432\u0430\u043d\u0442\u0430\u0436\u0435\u043d\u043e \u0430\u0432\u0442\u043e\u043c\u043e\u0431\u0456\u043b\u0456\u0432: " + loadedVehicles.size());
        loadedVehicles.forEach(System.out::println);
        System.out.println();

        System.out.println("=== 2. \u0421\u043f\u0440\u043e\u0431\u0430 \u043f\u0440\u043e\u0447\u0438\u0442\u0430\u0442\u0438 \u0432\u0456\u0434\u0441\u0443\u0442\u043d\u0456\u0439 \u0444\u0430\u0439\u043b ===");
        List<Vehicle> missingResult = VehicleCsvReader.readFromFile(Path.of("data/non_existent.csv"));
        System.out.println("\u041f\u0440\u043e\u0433\u0440\u0430\u043c\u0430 \u043f\u0440\u043e\u0434\u043e\u0432\u0436\u0438\u043b\u0430 \u0440\u043e\u0431\u043e\u0442\u0443, \u043f\u043e\u0432\u0435\u0440\u043d\u0443\u0442\u043e \u0437\u0430\u043f\u0438\u0441\u0456\u0432: " + missingResult.size() + "\n");

        System.out.println("=== 3. \u041d\u0435\u043a\u043e\u0440\u0435\u043a\u0442\u043d\u0435 \u0437\u043d\u0430\u0447\u0435\u043d\u043d\u044f \u0432 \u0441\u0435\u0442\u0442\u0435\u0440\u0456 \u0437\u043c\u0456\u043d\u044e\u0432\u0430\u043d\u043e\u0433\u043e \u043a\u043b\u0430\u0441\u0443 Shipment ===");
        Client client = Client.of("12345678", "Nova Global Express", "+380501112233");
        Shipment shipment = new Shipment("TRK-555", client, CargoType.FRAGILE, 1200.0,
                LocalDate.now().minusDays(1), ShipmentStatus.REGISTERED);
        try {
            shipment.setStatus(null);
        } catch (IllegalArgumentException e) {
            log.warn("Rejected invalid status update for shipment {}: {}", shipment.getTrackingNumber(), e.getMessage());
            System.out.println("\u0412\u043f\u0456\u0439\u043c\u0430\u043d\u043e IllegalArgumentException \u0443 \u0441\u0435\u0442\u0442\u0435\u0440\u0456: " + e.getMessage());
            System.out.println("\u041f\u043e\u0442\u043e\u0447\u043d\u0438\u0439 \u0441\u0442\u0430\u0442\u0443\u0441 \u0437\u0430\u043b\u0438\u0448\u0438\u0432\u0441\u044f: " + shipment.getStatus());
        }
    }
}