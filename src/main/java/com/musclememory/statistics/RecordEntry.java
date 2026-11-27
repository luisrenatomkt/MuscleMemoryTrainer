package com.musclememory.statistics;

public class RecordEntry {
    public double value;
    public long timestamp;
    public String exercise;
    public int difficulty;
    public String metric;

    public RecordEntry() {}

    public RecordEntry(double value, long timestamp, String exercise, int difficulty, String metric) {
        this.value = value;
        this.timestamp = timestamp;
        this.exercise = exercise;
        this.difficulty = difficulty;
        this.metric = metric;
    }
}
