package org.example;

public record Triangle(double sideA, double sideB, double sideC) implements Shape {
    public Triangle {
        if (!Double.isFinite(sideA) || sideA <= 0
                || !Double.isFinite(sideB) || sideB <= 0
                || !Double.isFinite(sideC) || sideC <= 0) {
            throw new IllegalArgumentException("Triangle sides must be finite and greater than zero.");
        }
        if (!(sideA + sideB > sideC)
                || !(sideA + sideC > sideB)
                || !(sideB + sideC > sideA)) {
            throw new IllegalArgumentException("Side lengths must satisfy the triangle inequality.");
        }
    }
}
