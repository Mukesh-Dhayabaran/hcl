package org.example;

public record Rectangle(double width, double height) implements Shape {
    public Rectangle {
        if (!Double.isFinite(width) || width <= 0) {
            throw new IllegalArgumentException("Width must be finite and greater than zero.");
        }
        if (!Double.isFinite(height) || height <= 0) {
            throw new IllegalArgumentException("Height must be finite and greater than zero.");
        }
    }
}
