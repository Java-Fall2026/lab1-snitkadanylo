package ua.delivery.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.delivery.model.Vehicle;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class VehicleCsvReader {

    private static final Logger log = LoggerFactory.getLogger(VehicleCsvReader.class);

    private VehicleCsvReader() {
    }

    public static List<Vehicle> readFromFile(Path filePath) {
        List<Vehicle> vehicles = new ArrayList<>();
        int lineNumber = 0;

        try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            lineNumber++;
            if (header == null) {
                log.warn("CSV file {} is empty", filePath);
                return vehicles;
            }

            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                try {
                    Vehicle vehicle = parseLine(line, lineNumber);
                    vehicles.add(vehicle);
                } catch (InvalidDataException e) {
                    log.warn("Skipping invalid row: {}", e.getMessage());
                }
            }
            log.info("Loaded {} vehicles from {}", vehicles.size(), filePath);
        } catch (NoSuchFileException e) {
            log.error("CSV file not found: {}", filePath, e);
        } catch (IOException e) {
            log.error("Failed to read CSV file: {}", filePath, e);
        } finally {
            log.info("Finished processing file: {}", filePath);
        }

        return vehicles;
    }

    public static Vehicle parseLine(String line, int lineNumber) throws InvalidDataException {
        try {
            String[] parts = line.split(",", -1);
            if (parts.length != 3) {
                throw new IndexOutOfBoundsException("Expected 3 columns, got " + parts.length);
            }
            String vinCode = parts[0];
            String model = parts[1];
            double maxWeightKg = Double.parseDouble(parts[2].trim());
            return Vehicle.of(vinCode, model, maxWeightKg);
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            throw new InvalidDataException("Invalid data at line " + lineNumber + ": " + e.getMessage(), e);
        }
    }
}