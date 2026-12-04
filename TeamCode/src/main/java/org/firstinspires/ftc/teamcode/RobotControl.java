package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;

import java.util.Optional;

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
 * Servos:
 * - flywheelGate: Not sure which buttons
 */

public class RobotControl {
    private Optional<DcMotor> driveMotor0;
    private Optional<DcMotor> driveMotor1;
    private Optional<DcMotor> driveMotor2;
    private Optional<DcMotor> driveMotor3;

    private Optional<DcMotor> intakeMotor;
    private Optional<DcMotor> flywheelMotor;
    private Optional<DcMotor> kickerMotor;
    private Optional<CRServo> gateServo;

    private boolean intakeOn;
    private boolean intakeReversed;
    private boolean kickerOn;
    private boolean kickerReversed;
    private boolean gateServoReversed;
    private float flywheelMotorPower;
    private String hardwareMapWarnings;
    public RobotControl(HardwareMap hwMap) {
        // Must be initialized BEFORE the tryGet* calls below, otherwise their warnings get wiped out
        hardwareMapWarnings = "";

        driveMotor0 =      tryGetDcMotor(hwMap, "driveMotor0");
        driveMotor1 =      tryGetDcMotor(hwMap, "driveMotor1");
        driveMotor2 =      tryGetDcMotor(hwMap, "driveMotor2");
        driveMotor3 =      tryGetDcMotor(hwMap, "driveMotor3");

        intakeMotor   =    tryGetDcMotor(hwMap, "intakeMotor");
        flywheelMotor =    tryGetDcMotor(hwMap, "flywheelMotor");
        kickerMotor   =    tryGetDcMotor(hwMap, "kickerMotor");
        gateServo     =    tryGetCrServo(hwMap, "gateServo");

        intakeOn = false;
        intakeReversed = false;
        kickerOn = false;
        kickerReversed = false;
        flywheelMotorPower = 0;
        gateServoReversed = false;
    }

    public void preStepLoop() { // Anything that needs to run before the loop that calls step()
        driveMotor0.ifPresent(motor -> motor.setDirection(DcMotor.Direction.REVERSE)); // Left motors
        driveMotor2.ifPresent(motor -> motor.setDirection(DcMotor.Direction.REVERSE));
        driveMotor1.ifPresent(motor -> motor.setDirection(DcMotor.Direction.FORWARD)); // Right motors
        driveMotor3.ifPresent(motor -> motor.setDirection(DcMotor.Direction.FORWARD));

        gateServo.ifPresent(servo -> servo.setPower(0.5)); // Always on
        gateServo.ifPresent(servo -> servo.setDirection(DcMotorSimple.Direction.REVERSE)); // TODO REMOVE THIS
    }

    public void resetAllPowers() {
        driveMotor0.ifPresent(motor -> motor.setPower(0));
        driveMotor1.ifPresent(motor -> motor.setPower(0));
        driveMotor2.ifPresent(motor -> motor.setPower(0));
        driveMotor3.ifPresent(motor -> motor.setPower(0));

        intakeMotor.ifPresent(motor -> motor.setPower(0));
        flywheelMotor.ifPresent(motor -> motor.setPower(0));
        kickerMotor.ifPresent(motor -> motor.setPower(0));
        gateServo.ifPresent(servo -> servo.setPower(0));

        intakeOn = false;
        intakeReversed = false;
        kickerOn = false;
        kickerReversed = false;
        flywheelMotorPower = 0;
        gateServoReversed = false;
    }

    // gamepad1.left_stick_x, gamepad1.left_stick_y, gamepad1.right_stick_x, gamepad1.left_bumper, gamepad1.right_bumper, gamepad1.right_trigger
    public void step(float leftStickX, float leftStickY, float rightStickX, boolean leftBumperWasPressed, boolean leftTriggerWasPressed, boolean rightBumperWasPressed, boolean rightTriggerWasPressed, boolean dpadUpWasPressed, boolean dpadDownWasPressed, boolean xWasPressed) {
        double turn = rightStickX;
        double forward = -leftStickY;
        double strafe = leftStickX;

        double wheelPower0 = forward + strafe + turn;
        double wheelPower1 = forward - strafe - turn;
        double wheelPower2 = forward - strafe + turn;
        double wheelPower3 = forward + strafe - turn;

        double max = Math.max(1.0, Math.max(
                Math.max(Math.abs(wheelPower0), Math.abs(wheelPower1)),
                Math.max(Math.abs(wheelPower2), Math.abs(wheelPower3))));

        driveMotor0.ifPresent(motor -> motor.setPower(wheelPower0 / max));
        driveMotor1.ifPresent(motor -> motor.setPower(wheelPower1 / max));
        driveMotor2.ifPresent(motor -> motor.setPower(wheelPower2 / max));
        driveMotor3.ifPresent(motor -> motor.setPower(wheelPower3 / max));

        // Intake + kicker motor
        // The kicker motor should not have any functionality if the intake motor is disconnected
        if (intakeMotor.isPresent()) {
            if (rightBumperWasPressed) { // Forward
                if (intakeOn) {
                    if (!intakeReversed) intakeOn = false; // Intake is on and spinning forward -> off
                    else intakeReversed = false; // Intake is on and spinning reversed -> spinning forward
                }
                else { // Intake is not on -> Intake is on and spinning forward
                    intakeOn = true;
                    intakeReversed = false;
                }
            }
            if (rightTriggerWasPressed) { // Reverse
                if (intakeOn) {
                    if (intakeReversed) intakeOn = false; // Intake is on and spinning reversed -> off
                    else intakeReversed = true; // Intake is on and spinning forward -> spinning reversed
                }
                else { // Intake is not on -> Intake is on and spinning reversed
                    intakeOn = true;
                    intakeReversed = true;
                }
            }
            if (intakeOn) intakeMotor.get().setPower(1);
            else intakeMotor.get().setPower(0);

            if (intakeReversed) intakeMotor.get().setDirection(DcMotorSimple.Direction.REVERSE);
            else intakeMotor.get().setDirection(DcMotorSimple.Direction.FORWARD);
        }

        if (kickerMotor.isPresent()) {
            if (leftBumperWasPressed) { // Forward
                if (kickerOn) {
                    if (!kickerReversed) kickerOn = false; // Intake is on and spinning forward -> off
                    else kickerReversed = false; // Intake is on and spinning reversed -> spinning forward
                }
                else { // Intake is not on -> Intake is on and spinning forward
                    kickerOn = true;
                    kickerReversed = false;
                }
            }
            if (leftTriggerWasPressed) { // Reverse
                if (kickerOn) {
                    if (kickerReversed) kickerOn = false; // Intake is on and spinning reversed -> off
                    else kickerReversed = true; // Intake is on and spinning forward -> spinning reversed
                }
                else { // Intake is not on -> Intake is on and spinning reversed
                    kickerOn = true;
                    kickerReversed = true;
                }
            }
            if (kickerOn) kickerMotor.get().setPower(1);
            else kickerMotor.get().setPower(0);

            if (kickerReversed) kickerMotor.get().setDirection(DcMotorSimple.Direction.REVERSE);
            else kickerMotor.get().setDirection(DcMotorSimple.Direction.FORWARD);
        }

        // Flywheel motor
        if (flywheelMotor.isPresent()) {
            if (dpadUpWasPressed) flywheelMotorPower = Math.min(1f, Math.round((flywheelMotorPower + 0.1f) * 10f) / 10f);
            if (dpadDownWasPressed) flywheelMotorPower = Math.max(0f, Math.round((flywheelMotorPower - 0.1f) * 10f) / 10f);

            flywheelMotor.get().setPower(flywheelMotorPower);
        }

        // Gate servo
        if (gateServo.isPresent()) {
            if (xWasPressed) gateServoReversed = !gateServoReversed;
            if (gateServoReversed) gateServo.get().setDirection(DcMotorSimple.Direction.REVERSE);
            else gateServo.get().setDirection(DcMotorSimple.Direction.FORWARD);
            gateServo.get().setPower(0.5);
        }
    }

    public String getHardwareMapWarnings() {
        return hardwareMapWarnings;
    }

    private Optional<DcMotor> tryGetDcMotor(HardwareMap hwMap, String motorName) {
        try {
            return Optional.of(hwMap.dcMotor.get(motorName));
        } catch (Exception ex) {
            hardwareMapWarnings += String.format("Motor %s unable to connect; ", motorName);
            return Optional.empty();
        }
    }

    private Optional<CRServo> tryGetCrServo(HardwareMap hwMap, String servoName) {
        try {
            return Optional.of(hwMap.crservo.get(servoName));
        } catch (Exception ex) {
            hardwareMapWarnings += String.format("Servo %s unable to connect; ", servoName);
            return Optional.empty();
        }
    }
}