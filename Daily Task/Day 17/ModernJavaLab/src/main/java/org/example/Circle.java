package org.example;

public record Circle(double radius) implements Shape {
    public Circle {
        if (!Double.isFinite(radius) || radius <= 0) {
            throw new IllegalArgumentException("Radius must be finite and greater than zero.");
        }
    }
}
