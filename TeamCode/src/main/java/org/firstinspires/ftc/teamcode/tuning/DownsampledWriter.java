package org.firstinspires.ftc.teamcode.tuning;

import com.acmerobotics.roadrunner.ftc.FlightRecorder;

public final class DownsampledWriter {
    private final String ch;
    private final long periodNanos;
    private long lastWriteNanos;

    public DownsampledWriter(String ch, long periodNanos) {
        this.ch = ch;
        this.periodNanos = periodNanos;
    }

    public void write(Object msg) {
        long now = System.nanoTime();
        if (now - lastWriteNanos >= periodNanos) {
            FlightRecorder.write(ch, msg);
            lastWriteNanos = now;
        }
    }
}
