package ua.delivery;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.delivery.model.CargoType;
import ua.delivery.model.Client;
import ua.delivery.model.Shipment;
import ua.delivery.model.ShipmentStatus;
import ua.delivery.model.Vehicle;
import ua.delivery.repository.DuplicateIdentityException;
import ua.delivery.repository.GenericRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GenericRepositoryTest {

    @Test
    @DisplayName("Should add item and find it by identity")
    void shouldAddAndFindItemByIdentity() {
        GenericRepository<Vehicle> repo = new GenericRepository<>("Vehicles", Vehicle::vinCode);
        Vehicle vehicle = Vehicle.of("1HGCR2F83HA000001", "Volvo FH16", 20000.0);

        repo.add(vehicle);
        Optional<Vehicle> found = repo.findByIdentity("1HGCR2F83HA000001");

        assertTrue(found.isPresent());
        assertEquals(vehicle, found.get());
    }

    @Test
    @DisplayName("Should return empty Optional when identity is absent")
    void shouldReturnEmptyOptionalWhenIdentityNotFound() {
        GenericRepository<Vehicle> repo = new GenericRepository<>("Vehicles", Vehicle::vinCode);

        Optional<Vehicle> found = repo.findByIdentity("NON_EXISTENT_VIN");

        assertTrue(found.isEmpty());
    }

    @Test
    @DisplayName("Should throw DuplicateIdentityException with repo name and id on duplicate add")
    void shouldThrowDuplicateIdentityExceptionOnDuplicateAdd() {
        GenericRepository<Vehicle> repo = new GenericRepository<>("Vehicles", Vehicle::vinCode);
        Vehicle v1 = Vehicle.of("1HGCR2F83HA000001", "Volvo FH16", 20000.0);
        Vehicle v2 = Vehicle.of("1HGCR2F83HA000001", "Volvo FH16 Copy", 18000.0);

        repo.add(v1);
        DuplicateIdentityException ex = assertThrows(
                DuplicateIdentityException.class,
                () -> repo.add(v2)
        );

        assertTrue(ex.getMessage().contains("1HGCR2F83HA000001"));
        assertTrue(ex.getMessage().contains("Vehicles"));
    }

    @Test
    @DisplayName("Should return false and keep size unchanged when addIfAbsent receives duplicate")
    void shouldReturnFalseOnAddIfAbsentWithDuplicate() {
        GenericRepository<Client> repo = new GenericRepository<>("Clients", Client::taxId);
        Client c1 = Client.of("12345678", "Nova Global", "+380501112233");
        Client c2 = Client.of("12345678", "Other Company", "+380509998877");

        assertTrue(repo.addIfAbsent(c1));
        assertFalse(repo.addIfAbsent(c2));
        assertEquals(1, repo.size());
    }

    @Test
    @DisplayName("Should remove existing item and return false for missing item")
    void shouldRemoveExistingAndReturnFalseForMissingItem() {
        GenericRepository<Client> repo = new GenericRepository<>("Clients", Client::taxId);
        Client client = Client.of("12345678", "Nova Global", "+380501112233");
        repo.add(client);

        assertTrue(repo.removeByIdentity("12345678"));
        assertEquals(0, repo.size());
        assertFalse(repo.removeByIdentity("12345678"));
    }

    @Test
    @DisplayName("Should prevent external modification of repository via findAll result")
    void shouldNotModifyRepositoryWhenMutatingFindAllResult() {
        GenericRepository<Vehicle> repo = new GenericRepository<>("Vehicles", Vehicle::vinCode);
        repo.add(Vehicle.of("1HGCR2F83HA000001", "Volvo FH16", 20000.0));

        List<Vehicle> snapshot = repo.findAll();

        assertThrows(UnsupportedOperationException.class, snapshot::clear);
        assertEquals(1, repo.size());
    }

    @Test
    @DisplayName("Should work with multiple different domain types including mutable class")
    void shouldWorkWithMultipleDomainTypes() {
        GenericRepository<Client> clientRepo = new GenericRepository<>("Clients", Client::taxId);
        GenericRepository<Shipment> shipmentRepo =
                new GenericRepository<>("Shipments", Shipment::getTrackingNumber);

        Client client = Client.of("87654321", "Karpaty Logistic", "+380672223344");
        Shipment shipment = new Shipment("TRK-777", client, CargoType.FRAGILE, 300.0,
                LocalDate.now().minusDays(1), ShipmentStatus.REGISTERED);

        clientRepo.add(client);
        shipmentRepo.add(shipment);
        shipment.setStatus(ShipmentStatus.DELIVERED);

        assertEquals(1, clientRepo.size());
        assertEquals(1, shipmentRepo.size());
        assertEquals(ShipmentStatus.DELIVERED,
                shipmentRepo.findByIdentity("TRK-777").orElseThrow().getStatus());
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when adding null or item with blank identity")
    void shouldThrowIllegalArgumentExceptionOnNullOrBlankIdentity() {
        GenericRepository<Vehicle> repo = new GenericRepository<>("Vehicles", Vehicle::vinCode);
        GenericRepository<String> blankIdRepo = new GenericRepository<>("Strings", s -> "   ");

        assertThrows(IllegalArgumentException.class, () -> repo.add(null));
        assertThrows(IllegalArgumentException.class, () -> blankIdRepo.add("test"));
    }

    @Test
    @DisplayName("Should add collection of elements using addAll")
    void shouldAddAllElementsFromCollection() {
        GenericRepository<Vehicle> repo = new GenericRepository<>("Vehicles", Vehicle::vinCode);
        List<Vehicle> batch = List.of(
                Vehicle.of("1HGCR2F83HA000001", "Volvo FH16", 20000.0),
                Vehicle.of("2T1BURHE0JC000002", "Mercedes Actros", 18500.0)
        );

        repo.addAll(batch);

        assertEquals(2, repo.size());
    }
}