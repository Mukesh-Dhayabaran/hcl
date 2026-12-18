package com.iams.exception;

public class AssetRequestNotFoundException extends RuntimeException {

    public AssetRequestNotFoundException(String message) {
        super(message);
    }
}
