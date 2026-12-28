package com.hcl.assignment7.service;

public final class GradeCalculator {
    public enum Result {
        PASS,
        FAIL
    }

    public Result calculate(int marks) {
        if (marks < 0 || marks > 100) {
            throw new IllegalArgumentException("Marks must be between 0 and 100");
        }
        return marks >= 50 ? Result.PASS : Result.FAIL;
    }
}
