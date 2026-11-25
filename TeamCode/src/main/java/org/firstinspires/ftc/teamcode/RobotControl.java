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
    private boolean gateServoReversed;
    public RobotControl(HardwareMap hwMap) {
        driveMotor0 =      tryGetDcMotor(hwMap, "driveMotor0");
        driveMotor1 =      tryGetDcMotor(hwMap, "driveMotor1");
        driveMotor2 =      tryGetDcMotor(hwMap, "driveMotor2");
        driveMotor3 =      tryGetDcMotor(hwMap, "driveMotor3");

        driveMotor0.ifPresent(motor -> motor.setDirection(DcMotor.Direction.REVERSE)); // Left motors
        driveMotor2.ifPresent(motor -> motor.setDirection(DcMotor.Direction.REVERSE));
        driveMotor1.ifPresent(motor -> motor.setDirection(DcMotor.Direction.FORWARD)); // Right motors
        driveMotor3.ifPresent(motor -> motor.setDirection(DcMotor.Direction.FORWARD));

        intakeMotor   =    tryGetDcMotor(hwMap, "intakeMotor");
        flywheelMotor =    tryGetDcMotor(hwMap, "flywheelMotor");
        kickerMotor   =    tryGetDcMotor(hwMap, "kickerMotor");
        gateServo     =    tryGetCrServo(hwMap, "gateServo");

        gateServo.ifPresent(motor -> motor.setPower(0.5)); // Always on

        intakeOn = false;
        intakeReversed = false;
    }

    // gamepad1.left_stick_x, gamepad1.left_stick_y, gamepad1.right_stick_x, gamepad1.left_bumper, gamepad1.right_bumper, gamepad1.right_trigger
    public void step(float leftStickX, float leftStickY, float rightStickX, boolean leftBumper, boolean rightBumperWasPressed, boolean rightTriggerWasPressed, boolean xWasPressed) {
        double turn = rightStickX;
        double forward = -leftStickY;
        double strafe = leftStickX;

        double wheelPower0 = forward + strafe + turn;
        double wheelPower1 = forward - strafe - turn;
        double wheelPower2 = forward - strafe + turn;
        double wheelPower3 = forward + strafe - turn;

        double max = Math.max(1.0, Math.max(
                Math.max(wheelPower0, wheelPower1),
                Math.max(wheelPower2, wheelPower3)));

        driveMotor0.ifPresent(motor -> motor.setPower(wheelPower0 / max));
        driveMotor1.ifPresent(motor -> motor.setPower(wheelPower1 / max));
        driveMotor2.ifPresent(motor -> motor.setPower(wheelPower2 / max));
        driveMotor3.ifPresent(motor -> motor.setPower(wheelPower3 / max));

        // Intake + kicker motor
        // The kicker motor should not have any functionality if the intake motor is disconnected
        if (intakeMotor.isPresent()) {
            if (rightBumperWasPressed) intakeOn = !intakeOn;
            if (rightTriggerWasPressed) intakeReversed = !intakeReversed;

            if (intakeOn) {
                intakeMotor.get().setPower(1);
                kickerMotor.ifPresent(motor -> motor.setPower(1));
            }
            else {
                intakeMotor.get().setPower(0);
                kickerMotor.ifPresent(motor -> motor.setPower(0));
            }

            if (intakeReversed) {
                intakeMotor.get().setDirection(DcMotorSimple.Direction.REVERSE);
                kickerMotor.ifPresent(motor -> motor.setDirection(DcMotorSimple.Direction.REVERSE));
            }
            else {
                intakeMotor.get().setDirection(DcMotorSimple.Direction.FORWARD);
                kickerMotor.ifPresent(motor -> motor.setDirection(DcMotorSimple.Direction.FORWARD));
            }
        }

        // Flywheel motor
        if (flywheelMotor.isPresent()) {
            if (leftBumper) flywheelMotor.get().setPower(1);
            else flywheelMotor.get().setPower(0);
        }

        // Gate servo
        if (gateServo.isPresent()) {
            if (xWasPressed) gateServoReversed = !gateServoReversed;
            if (gateServoReversed) gateServo.get().setDirection(DcMotorSimple.Direction.REVERSE);
            else gateServo.get().setDirection(DcMotorSimple.Direction.FORWARD);
        }
    }

    private Optional<DcMotor> tryGetDcMotor(HardwareMap hwMap, String motorName) {
        try {
            return Optional.of(hwMap.dcMotor.get(motorName));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    private Optional<CRServo> tryGetCrServo(HardwareMap hwMap, String servoName) {
        try {
            return Optional.of(hwMap.crservo.get(servoName));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }
}