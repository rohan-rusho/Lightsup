package com.rohanrusho.trailvault.tracking.filter;

/**
 * Exponential moving average smoother with hysteresis threshold for GPS altitude noise.
 */
public class ElevationSmoother {

    private float alpha;
    private float hysteresisM;
    private boolean initialized;
    private double smoothedAlt;
    private double anchorAlt;
    private double minAlt;
    private double maxAlt;
    private double totalAscent;
    private double totalDescent;

    public ElevationSmoother(float alpha, float hysteresisM) {
        this.alpha = Math.max(0.05f, Math.min(1.0f, alpha));
        this.hysteresisM = Math.max(0.5f, hysteresisM);
    }

    public void configure(float alpha, float hysteresisM) {
        this.alpha = Math.max(0.05f, Math.min(1.0f, alpha));
        this.hysteresisM = Math.max(0.5f, hysteresisM);
    }

    public void reset() {
        initialized = false;
        smoothedAlt = 0;
        anchorAlt = 0;
        minAlt = 0;
        maxAlt = 0;
        totalAscent = 0;
        totalDescent = 0;
    }

    public double addSample(double rawAltitudeM) {
        if (!initialized) {
            initialized = true;
            smoothedAlt = rawAltitudeM;
            anchorAlt = rawAltitudeM;
            minAlt = rawAltitudeM;
            maxAlt = rawAltitudeM;
            return smoothedAlt;
        }
        smoothedAlt = alpha * rawAltitudeM + (1.0 - alpha) * smoothedAlt;
        if (smoothedAlt < minAlt) minAlt = smoothedAlt;
        if (smoothedAlt > maxAlt) maxAlt = smoothedAlt;

        double diff = smoothedAlt - anchorAlt;
        if (diff >= hysteresisM) {
            totalAscent += diff;
            anchorAlt = smoothedAlt;
        } else if (diff <= -hysteresisM) {
            totalDescent += (-diff);
            anchorAlt = smoothedAlt;
        }
        return smoothedAlt;
    }

    public boolean isInitialized() { return initialized; }
    public double getSmoothedAlt() { return smoothedAlt; }
    public double getMinAlt() { return minAlt; }
    public double getMaxAlt() { return maxAlt; }
    public double getTotalAscent() { return totalAscent; }
    public double getTotalDescent() { return totalDescent; }
}
