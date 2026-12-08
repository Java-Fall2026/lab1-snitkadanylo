package ua.delivery.model;

import ua.delivery.util.DeliveryUtils;

import java.util.Comparator;
import java.util.Objects;

public record Vehicle(String vinCode, String model, double maxWeightKg) implements Comparable<Vehicle> {

    private static final Comparator<Vehicle> NATURAL_ORDER = Comparator
            .comparing(Vehicle::vinCode)
            .thenComparing(Vehicle::model)
            .thenComparingDouble(Vehicle::maxWeightKg);

    public Vehicle {
        vinCode = DeliveryUtils.cleanText(vinCode, "vinCode");
        model = DeliveryUtils.cleanText(model, "model");
        DeliveryUtils.validatePositive(maxWeightKg, "maxWeightKg");
    }

    public static Vehicle of(String vinCode, String model, double maxWeightKg) {
        return new Vehicle(vinCode, model, maxWeightKg);
    }

    @Override
    public int compareTo(Vehicle other) {
        Objects.requireNonNull(other, "Cannot compare Vehicle to null");
        return NATURAL_ORDER.compare(this, other);
    }
}