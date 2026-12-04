// Recording and playback are in the same file FOR NOW
package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.RobotControl;

import java.util.Objects;

@TeleOp // This is a TeleOP just for the purpose of recording
// The AutoOP will only play back
public class RecordPlaybackOP extends LinearOpMode {
    /*
     * Motors:
     * - driveMotor0/1/2/3: lstick/rstick
     * - driveMotor arrangement:
     * - 0====================1
     * - |                    |
     * - 2====================3
     * - intakeMotor: RB is forward, RT is backward / both buttons are direction presets / they turn off the motor if already on that preset / they start the motor if it is not started
     * - flywheelMotor: LB hold
     * - kickerWheelMotor: LB hold
     */
    private RobotControl robotControl;
    private Recorder recorder;

    private enum Modes {
        MENU,
        RECORDING,
        POST_RECORDING,
        PLAYBACK,
        POST_PLAYBACK,
        REPOSITION,
        POST_REPOSITION
    }

    // volatile: read/written by both the OpMode thread and the Recorder's scheduler thread
    private volatile Modes mode;
    private volatile boolean playbackHasStopped;

    private void stepMenu() {
        telemetry.addData("Status", "[Menu] Press (B) to record | Press (A) to play back | Press (Y) to reposition");
        if (gamepad1.bWasPressed()) {
            // recording
            mode = Modes.RECORDING;
            recorder.startRecording();
        } else if (gamepad1.aWasPressed()) {
            // playback
            if (recorder.hasRecording()) {
                playbackHasStopped = false;
                mode = Modes.PLAYBACK;
                if (!recorder.startPlayback()) {
                    mode = Modes.MENU;
                }
            } else {
                telemetry.addData("Warning", "No recording yet - press (B) to record first");
            }
        } else if (gamepad1.yWasPressed()) {
            // reposition
            mode = Modes.REPOSITION;
        }
    }

    private void stepRecording() {
        telemetry.addData("Status", "[Recording] Press (B) to stop");
        moveBot();
        if (gamepad1.bWasPressed()) {
            recorder.stopRecording();
            mode = Modes.POST_RECORDING;
        }
    }

    private void stepPlayback() {
        telemetry.addData("Status", "[Playback] Press (A) to cancel");
        if (gamepad1.aWasPressed() || playbackHasStopped) {
            playbackHasStopped = false;
            recorder.stopPlayback();
            mode = Modes.POST_PLAYBACK;
        }
    }

    private void stepReposition() {
        telemetry.addData("Status", "[Repositioning] Press (Y) to cancel");
        moveBot();
        if (gamepad1.yWasPressed()) {
            playbackHasStopped = false;
            mode = Modes.POST_REPOSITION;
        }
    }

    private void stepPostRecording() {
        telemetry.addData("Status", "Recording stopped | Press (B) to continue");
        robotControl.resetAllPowers();
        if (gamepad1.bWasPressed()) {
            mode = Modes.MENU;
        }
    }

    private void stepPostPlayback() {
        telemetry.addData("Status", "Playback stopped | Press (A) to continue");
        robotControl.resetAllPowers();
        if (gamepad1.aWasPressed()) {
            mode = Modes.MENU;
        }
    }

    private void stepPostRepositioning() {
        telemetry.addData("Status", "Repositioning stopped | Press (Y) to continue");
        robotControl.resetAllPowers();
        if (gamepad1.yWasPressed()) {
            mode = Modes.MENU;
        }
    }

    private void moveBot() {
        if (mode == Modes.PLAYBACK) {
            // Yes, all the fields prefixed with recorder.playback are PUBLIC fields.
            // Yes, this is INTENTIONAL. It avoids the overhead of calling a bunch of getter methods instead, and it matches with how gamepad1.<property. are all public.
            // step() method signature: public step(float leftStickX, float leftStickY, float rightStickX, boolean leftBumper, boolean rightBumper, float rightTrigger)
            robotControl.step(recorder.playbackLeftStickX, recorder.playbackLeftStickY, recorder.playbackRightStickX, recorder.playbackLeftBumperWasPressed, recorder.playbackLeftTriggerWasPressed, recorder.playbackRightBumperWasPressed, recorder.playbackRightTriggerWasPressed, recorder.playbackDpadUpWasPressed, recorder.playbackDpadDownWasPressed, recorder.playbackXWasPressed);
        } else {
            boolean leftBumper = gamepad1.leftBumperWasPressed();
            boolean leftTrigger = gamepad1.leftTriggerWasPressed();
            boolean rightBumper = gamepad1.rightBumperWasPressed();
            boolean rightTrigger = gamepad1.rightTriggerWasPressed();
            boolean dpadUp = gamepad1.dpadUpWasPressed();
            boolean dpadDown = gamepad1.dpadDownWasPressed();
            boolean xPressed = gamepad1.xWasPressed();

            if (mode == Modes.RECORDING) {
                recorder.latchControlButtons(leftBumper, leftTrigger, rightBumper, rightTrigger, dpadUp, dpadDown, xPressed);
            }

            robotControl.step(gamepad1.left_stick_x, gamepad1.left_stick_y, gamepad1.right_stick_x, leftBumper, leftTrigger, rightBumper, rightTrigger, dpadUp, dpadDown, xPressed);
        }
    }

    private void playbackStopped() {
        playbackHasStopped = true;
    }

    @Override
    public void runOpMode() throws InterruptedException {
        try {
            robotControl = new RobotControl(hardwareMap);

            mode = Modes.MENU;

            playbackHasStopped = false;
            recorder = new Recorder(gamepad1, this::moveBot, this::playbackStopped);

            robotControl.preStepLoop();

            telemetry.addData("Status", "Initialized");
            if (!Objects.equals(robotControl.getHardwareMapWarnings(), "")) telemetry.addData("Hardware Map Issues", robotControl.getHardwareMapWarnings());
            telemetry.update();

            waitForStart();

            if (isStopRequested()) return;

            // CONTROL LOOP
            while (opModeIsActive()) {
                switch (mode) {
                    case MENU:
                        stepMenu();
                        break;
                    case RECORDING:
                        stepRecording();
                        break;
                    case PLAYBACK:
                        stepPlayback();
                        break;
                    case REPOSITION:
                        stepReposition();
                        break;
                    case POST_RECORDING:
                        stepPostRecording();
                        break;
                    case POST_PLAYBACK:
                        stepPostPlayback();
                        break;
                    case POST_REPOSITION:
                        stepPostRepositioning();
                        break;
                    default:
                        telemetry.addData("Status", "ERROR: You are not supposed to see this screen");
                }

                telemetry.update();
            }
        } finally {
            if (recorder != null) {
                recorder.close();
            }
            if (robotControl != null) {
                robotControl.resetAllPowers();
            }
        }
    }
}