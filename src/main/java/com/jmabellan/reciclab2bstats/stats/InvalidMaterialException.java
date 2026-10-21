package com.jmabellan.reciclab2bstats.stats;

public class InvalidMaterialException extends RuntimeException {
    public InvalidMaterialException(String raw) {
        super("Unknown material '" + raw + "', expected 'carton' or 'plastico'");
    }
}
