package ua.delivery;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.delivery.model.CargoType;
import ua.delivery.model.Client;
import ua.delivery.model.Shipment;
import ua.delivery.model.ShipmentStatus;
import ua.delivery.model.Vehicle;
import ua.delivery.model.Waybill;
import ua.delivery.util.DeliveryUtils;
import ua.delivery.util.InvalidDataException;
import ua.delivery.util.VehicleCsvReader;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeliveryLab3Test {

    @Test
    @DisplayName("Should create valid Vehicle from CSV line")
    void shouldParseValidVehicleLine() throws InvalidDataException {
        Vehicle vehicle = VehicleCsvReader.parseLine("1HGCR2F83HA000001,Volvo FH16,20000.0", 2);

        assertEquals("1HGCR2F83HA000001", vehicle.vinCode());
        assertEquals("Volvo FH16", vehicle.model());
        assertEquals(20000.0, vehicle.maxWeightKg());
    }

    @Test
    @DisplayName("Should throw InvalidDataException when CSV line has blank VIN")
    void shouldThrowExceptionOnBlankVinInCsv() {
        InvalidDataException ex = assertThrows(
                InvalidDataException.class,
                () -> VehicleCsvReader.parseLine(",Ford Transit,1500.0", 3)
        );
        assertTrue(ex.getMessage().contains("line 3"));
    }

    @Test
    @DisplayName("Should throw InvalidDataException when CSV line has negative weight")
    void shouldThrowExceptionOnNegativeWeightInCsv() {
        InvalidDataException ex = assertThrows(
                InvalidDataException.class,
                () -> VehicleCsvReader.parseLine("3VWDX7AJ5BM000004,MAN TGX,-500.0", 4)
        );
        assertTrue(ex.getMessage().contains("line 4"));
    }

    @Test
    @DisplayName("Should throw InvalidDataException when CSV line has wrong column count")
    void shouldThrowExceptionOnMissingColumnInCsv() {
        InvalidDataException ex = assertThrows(
                InvalidDataException.class,
                () -> VehicleCsvReader.parseLine("4S4BRBCC8E3000005,Scania R500", 5)
        );
        assertTrue(ex.getMessage().contains("line 5"));
    }

    @Test
    @DisplayName("Should calculate transit days correctly in DeliveryUtils")
    void shouldCalculateTransitDays() {
        Client client = Client.of("12345678", "Nova Global", "+380501112233");
        Vehicle vehicle = Vehicle.of("1HGCR2F83HA000001", "Volvo FH16", 20000.0);
        Shipment shipment = new Shipment("TRK-100", client, CargoType.STANDARD, 5000.0,
                LocalDate.now().minusDays(1), ShipmentStatus.REGISTERED);
        Waybill waybill = new Waybill(shipment, vehicle, LocalDate.now(), LocalDate.now().plusDays(4));

        assertEquals(4, DeliveryUtils.transitDays(waybill));
    }

    @Test
    @DisplayName("Should calculate vehicle load percentage correctly in DeliveryUtils")
    void shouldCalculateLoadPercent() {
        Client client = Client.of("12345678", "Nova Global", "+380501112233");
        Vehicle vehicle = Vehicle.of("1HGCR2F83HA000001", "Volvo FH16", 20000.0);
        Shipment shipment = new Shipment("TRK-101", client, CargoType.FRAGILE, 4500.0,
                LocalDate.now().minusDays(1), ShipmentStatus.REGISTERED);
        Waybill waybill = new Waybill(shipment, vehicle, LocalDate.now(), LocalDate.now().plusDays(2));

        assertEquals(22.5, DeliveryUtils.loadPercent(waybill), 0.001);
    }
}