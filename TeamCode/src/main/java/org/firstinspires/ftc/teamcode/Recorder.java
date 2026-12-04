package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.hardware.Gamepad;

import java.util.Arrays;
import java.util.concurrent.*;

public class Recorder {
    private static final byte TPS = 30; // recording ticks per second
    private static final byte RECORDING_FRAME_SIZE = 2; // how many list items a full frame takes up
    
    /*
    * Recording data is an array that repeats every couple of items
    * Each input is two longs and is used as a bitset where
    * The high long and low long are combined into a 128-bit bitset
    * - Bits 0-31 are the float of gamepad1.left_stick_x
    * - Bits 32-63 are the float of gamepad1.left_stick_y
    * - Bits 64-95 are the float of gamepad1.right_stick_x
    * - Bits 65-127 are the 1-bit booleans of gamepad1.aWasPressed(), gamepad1.bWasPressed(), gamepad1.xWasPressed(), gamepad1.yWasPrssed(), gamepad1.left_bumper, gamepad1.right_bumper, gamepad1.dpadLeftWasPressed(), gamepad1.dpadUpWasPressed(), gamepad1.dpadRightWasPressed(), gamepad1.dpadDownWasPressed(), gamepad1.left_trigger > 0, gamepad1.right_bumper > 0 in that order (12 bits used, 20 bits wasted).
    * recordingData[0] = <high long of input on clock 1>
    * recordingData[1] = <low long of input on clock 1>
    * recordingData[2] = <high long of input on clock 2>
    * recordingData[3] = <low long of input on clock 2>
    */

    /*
    * Theoretically supports 2.3 years worth of recording.
    * (30 tps)*(2 items per tick) = items per second, or how many items take up one section 
    * (4294967296 items (the max value of recordingIndex)) / (60 items per second) = 71,582,788.26666667 seconds worth of max recording time
    * (71,582,788.26666667 seconds) / (60 seconds per minute) = 1,193,046.471111111 minutes worth of max recording time
    * (1,193,046.471111111 minutes) / (60 minutes per hour) = 19,884.10785185185 hours worth of max recording time
    * (19,884.10785185185 hours) / (24 hours per day) = 828.5044938271605 days worth of max recording time
    * (828.5044938271605 days) / (30 days per month) = 27.61681646090535 months worth of max recording time
    * (27.61681646090535 months) / (12 months per year) = 2.301401371742112 years worth of max recording time
    */
    private long[] recordingData;
    private int recordingIndex;
    private int playbackIndex;
    
    private final Gamepad gamepad1;
    private final ScheduledExecutorService scheduler;

    private long long1;
    private long long2;

    private final Runnable playbackCallback;
    private final Runnable playbackStoppedCallback;

    /*
     * THREAD SAFETY:
     * The scheduler thread (stepRecording/stepPlayback) and the OpMode thread (start/stop/close)
     * both touch `future`, `generation`, `recordingData` and the indices. Every method that does so
     * is synchronized on this Recorder, so `future` can never be nulled out by one thread between
     * another thread's null check and its .cancel() call (that race caused an E-STOP NPE).
     *
     * `generation` is bumped every time a task is cancelled. Each scheduled task remembers the
     * generation it was started with and does nothing if it no longer matches, so a tick that was
     * already waiting on the lock when stop()/close() ran can never drive the robot afterwards.
     */
    private ScheduledFuture<?> future;
    private int generation;

    // Latched edge-triggered button presses captured by the OpMode loop during recording so the
    // OpMode loop and the 30 TPS recorder thread don't steal *WasPressed() events from each other.
    private boolean latchedLeftBumper;
    private boolean latchedLeftTrigger;
    private boolean latchedRightBumper;
    private boolean latchedRightTrigger;
    private boolean latchedDpadUp;
    private boolean latchedDpadDown;
    private boolean latchedX;

    /*
    * These fields are public to avoid the potential overhead of
    * getter methods like getPlaybackLeftStickX()
    * It may not be 100% super clean code with perfect encapsulation, but
    * it definitely helps with performance when you're trying to read these variables
    * 30 times per second from another class
    */
    public float playbackLeftStickX;
    public float playbackLeftStickY;
    public float playbackRightStickX;
    public boolean playbackAWasPressed;
    public boolean playbackBWasPressed;
    public boolean playbackXWasPressed;
    public boolean playbackYWasPressed;
    public boolean playbackLeftBumperWasPressed;
    public boolean playbackRightBumperWasPressed;
    public boolean playbackDpadLeftWasPressed;
    public boolean playbackDpadRightWasPressed;
    public boolean playbackDpadUpWasPressed;
    public boolean playbackDpadDownWasPressed;
    public boolean playbackLeftTriggerWasPressed;
    public boolean playbackRightTriggerWasPressed;
    
    public Recorder(Gamepad gamepad, Runnable playbackCallback, Runnable playbackStoppedCallback) {
        this.gamepad1 = gamepad;
        // Use daemon thread factory so background timer threads do not block OpMode shutdown
        this.scheduler = Executors.newScheduledThreadPool(1, runnable -> {
            Thread thread = new Thread(runnable, "Recorder-Scheduler");
            thread.setDaemon(true);
            return thread;
        });
        this.playbackCallback = playbackCallback;
        this.playbackStoppedCallback = playbackStoppedCallback;
    }

    /**
     * Records edge-triggered button presses captured on the OpMode thread so they are not lost
     * between 30 TPS recorder ticks or stolen by competing *WasPressed() reads.
     */
    public synchronized void latchControlButtons(
            boolean leftBumperWasPressed,
            boolean leftTriggerWasPressed,
            boolean rightBumperWasPressed,
            boolean rightTriggerWasPressed,
            boolean dpadUpWasPressed,
            boolean dpadDownWasPressed,
            boolean xWasPressed
    ) {
        latchedLeftBumper |= leftBumperWasPressed;
        latchedLeftTrigger |= leftTriggerWasPressed;
        latchedRightBumper |= rightBumperWasPressed;
        latchedRightTrigger |= rightTriggerWasPressed;
        latchedDpadUp |= dpadUpWasPressed;
        latchedDpadDown |= dpadDownWasPressed;
        latchedX |= xWasPressed;
    }

    private void clearLatchedButtons() {
        latchedLeftBumper = false;
        latchedLeftTrigger = false;
        latchedRightBumper = false;
        latchedRightTrigger = false;
        latchedDpadUp = false;
        latchedDpadDown = false;
        latchedX = false;
    }

    public synchronized boolean hasRecording() {
        return recordingData != null && recordingIndex >= RECORDING_FRAME_SIZE;
    }

    private synchronized void stepRecording(int taskGeneration) {
        if (taskGeneration != generation) return; // Stale tick from a stopped/cancelled session
        if (recordingData == null) {
            recordingData = new long[TPS * 30 * RECORDING_FRAME_SIZE];
        }
        // Expand array size if less than 5 seconds remaining of allocated space
        if ((recordingData.length - recordingIndex) < (TPS * 5 * RECORDING_FRAME_SIZE)) {
            recordingData = Arrays.copyOf(recordingData, recordingData.length + (TPS * 30 * RECORDING_FRAME_SIZE));
        }

        // Convert gamepad data to two longs.
        // The low int MUST be masked with 0xFFFFFFFFL, otherwise a negative left_stick_y (stick pushed forward)
        // gets sign-extended and overwrites the high 32 bits, turning left_stick_x into NaN on playback.
        // Control buttons come from latched values so we don't steal *WasPressed() from RecordPlaybackOP.
        long1 = ((long) Float.floatToIntBits(gamepad1.left_stick_x) << 32) | (Float.floatToIntBits(gamepad1.left_stick_y) & 0xFFFFFFFFL);
        long2 = ((long) Float.floatToIntBits(gamepad1.right_stick_x) << 32)
                | ((latchedX ? 1 : 0) << 28)
                | ((latchedLeftBumper ? 1 : 0) << 26)
                | ((latchedRightBumper ? 1 : 0) << 25)
                | ((latchedDpadUp ? 1 : 0) << 23)
                | ((latchedDpadDown ? 1 : 0) << 21)
                | ((latchedLeftTrigger ? 1 : 0) << 20)
                | ((latchedRightTrigger ? 1 : 0) << 19);
        clearLatchedButtons();

        // Record it
        recordingData[recordingIndex++] = long1;
        recordingData[recordingIndex++] = long2;
    }

    public synchronized void startRecording() {
        cancelScheduledTask();
        clearLatchedButtons();
        this.recordingData = new long[TPS * 30 * RECORDING_FRAME_SIZE]; // 30sec worth of recording preallocated
        this.recordingIndex = 0;
        final int taskGeneration = generation;
        future = scheduler.scheduleWithFixedDelay(() -> stepRecording(taskGeneration), 0, 1000/TPS, TimeUnit.MILLISECONDS);
    }

    public synchronized boolean stopRecording() {
        cancelScheduledTask();
        return true;
    }

    private synchronized void stepPlayback(int taskGeneration) {
        if (taskGeneration != generation) return; // Stale tick from a stopped/cancelled session
        if (recordingData == null || playbackIndex >= recordingIndex || playbackIndex >= recordingData.length - 1) {
            cancelScheduledTask();
            if (this.playbackStoppedCallback != null) {
                this.playbackStoppedCallback.run();
            }
            return;
        }
        long1 = recordingData[playbackIndex++];
        long2 = recordingData[playbackIndex++];

        playbackLeftStickX = Float.intBitsToFloat((int) (long1 >>> 32));
        playbackLeftStickY = Float.intBitsToFloat((int) long1);
        playbackRightStickX = Float.intBitsToFloat((int) (long2 >>> 32));
        playbackAWasPressed = (long2 & (1 << 30)) > 0;
        playbackBWasPressed = (long2 & (1 << 29)) > 0;
        playbackXWasPressed = (long2 & (1 << 28)) > 0;
        playbackYWasPressed = (long2 & (1 << 27)) > 0;
        playbackLeftBumperWasPressed = (long2 & (1 << 26)) > 0;
        playbackRightBumperWasPressed = (long2 & (1 << 25)) > 0;
        playbackDpadLeftWasPressed = (long2 & (1 << 24)) > 0;
        playbackDpadUpWasPressed = (long2 & (1 << 23)) > 0;
        playbackDpadRightWasPressed = (long2 & (1 << 22)) > 0;
        playbackDpadDownWasPressed = (long2 & (1 << 21)) > 0;
        playbackLeftTriggerWasPressed = (long2 & (1 << 20)) > 0;
        playbackRightTriggerWasPressed = (long2 & (1 << 19)) > 0;

        if (this.playbackCallback != null) {
            this.playbackCallback.run();
        }
    }

    public synchronized boolean startPlayback() {
        if (!hasRecording()) return false;
        cancelScheduledTask();
        playbackIndex = 0;
        final int taskGeneration = generation;
        future = scheduler.scheduleWithFixedDelay(() -> stepPlayback(taskGeneration), 0, 1000/TPS, TimeUnit.MILLISECONDS);
        return true;
    }

    public boolean stopPlayback() {
        return stopRecording();
    }

    public synchronized void close() {
        cancelScheduledTask();
        if (scheduler != null && !scheduler.isShutdown()) {
            scheduler.shutdownNow();
        }
    }

    // Caller MUST hold this Recorder's lock (only called from synchronized methods).
    private void cancelScheduledTask() {
        generation++; // Invalidates any tick that is already queued/waiting on the lock
        ScheduledFuture<?> currentFuture = future; // Local copy: can't become null between check and use
        future = null;
        if (currentFuture != null) {
            currentFuture.cancel(false);
        }
    }
}