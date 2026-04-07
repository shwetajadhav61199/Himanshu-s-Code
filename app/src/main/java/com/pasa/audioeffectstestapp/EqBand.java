package com.pasa.audioeffectstestapp;

/**
 * Data model representing a single EQ frequency band.
 */
public class EqBand {
    private int dBValue;
    private final boolean isEnabled;

    public EqBand(int dBValue) {
        this.dBValue = dBValue;
        this.isEnabled = true;
    }

    //Getters & Setters
    public int getDBValue() {
        return dBValue;
    }

    public void setDBValue(int dBValue) {
        this.dBValue = dBValue;
    }

    public boolean isEnabled() {
        return isEnabled;
    }
}
