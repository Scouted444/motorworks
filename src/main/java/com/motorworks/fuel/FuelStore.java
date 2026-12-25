package com.motorworks.fuel;

/** Anything that holds fuel in litres: the big Fuel Tank and the Fuel Drum. */
public interface FuelStore {
    double getFuel();

    double fuelCapacity();

    void setFuel(double litres);

    default double space() {
        return fuelCapacity() - getFuel();
    }

    /** Adds fuel; returns how much fitted. */
    default double fill(double litres) {
        double add = Math.max(0, Math.min(litres, space()));
        setFuel(getFuel() + add);
        return add;
    }

    /** Takes up to {@code litres}; returns how much it gave. */
    default double drain(double litres) {
        double take = Math.max(0, Math.min(litres, getFuel()));
        setFuel(getFuel() - take);
        return take;
    }

    /** For comparators: 0 empty .. 15 full. */
    default int comparator() {
        double f = getFuel() / fuelCapacity();
        return f <= 0.0005 ? 0 : 1 + (int) Math.floor(f * 14);
    }
}
