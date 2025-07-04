package com.example.ir;

public class DataRecord {
    private String data;
    private long timestamp;

    public DataRecord(String data, long timestamp) {
        this.data = data;
        this.timestamp = timestamp;
    }

    public String getData() {
        return data;
    }

    public long getTimestamp() {
        return timestamp;
    }
}
