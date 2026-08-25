package com.example.ir;

public class DataRecord {
    private final String data;
    private final long   timestamp;
    private final float  spectro;   // µM
    private final float  electro;   // µM
    private final float  fused;     // µM score hybride
    private final int    ldrRaw;
    private final int    weRaw;

    // Constructeur complet
    public DataRecord(String data, long timestamp,
                      float spectro, float electro, float fused,
                      int ldrRaw, int weRaw) {
        this.data      = data;
        this.timestamp = timestamp;
        this.spectro   = spectro;
        this.electro   = electro;
        this.fused     = fused;
        this.ldrRaw    = ldrRaw;
        this.weRaw     = weRaw;
    }

    // Constructeur rétrocompatibilité (ancienne DB)
    public DataRecord(String data, long timestamp) {
        this(data, timestamp, 0f, 0f, 0f, 0, 0);
    }

    public String getData()      { return data; }
    public long   getTimestamp() { return timestamp; }
    public float  getSpectro()   { return spectro; }
    public float  getElectro()   { return electro; }
    public float  getFused()     { return fused; }
    public int    getLdrRaw()    { return ldrRaw; }
    public int    getWeRaw()     { return weRaw; }
}