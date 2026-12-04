// this opmode does nothing
package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;

@TeleOp // Defines class as a teleOP routine
public class NoOP extends LinearOpMode {
    /*
     * Motors:
     * - driveMotor1/2/3/4: 312 RPM motors
     * - driveMotor arrangement:
     * - 1====================2
     * - |                    |
     * - 3====================4
     * - intakeMotor: 1150 RPM motor for intake
     * - intakeToShooterMotor: Motor used to feed the flywheel
     * - spinFlywheelMotor: 6000 RPM motor used for spinning the flywheel
     * Servos:
     * - flywheelServo: CRServo used to adjust how big the flywheel is (the black 3d printed part)
     */
    private DcMotor spinFlywheelMotor;
    private DcMotor spinIntakeMotor;
    private DcMotor driveMotor0;
    private DcMotor driveMotor1;
    private DcMotor driveMotor2;
    private DcMotor driveMotor3;
    private DcMotor[] driveMotors;
    private DcMotor intakeToShooterMotor;
    private CRServo flywheelServo;

    // Safe lookups: missing hardware shows a telemetry warning instead of E-STOPping the OpMode
    private DcMotor tryGetDcMotor(String motorName) {
        try {
            return hardwareMap.dcMotor.get(motorName);
        } catch (Exception e) {
            telemetry.addData("Warning", "%s not found in hardware map", motorName);
            return null;
        }
    }

    private CRServo tryGetCrServo(String servoName) {
        try {
            return hardwareMap.crservo.get(servoName);
        } catch (Exception e) {
            telemetry.addData("Warning", "%s not found in hardware map", servoName);
            return null;
        }
    }

    @Override
    public void runOpMode() throws InterruptedException { // Main execution function
        // init
        intakeToShooterMotor = tryGetDcMotor("intakeToShooterMotor");
        spinFlywheelMotor = tryGetDcMotor("spinFlywheelMotor");
        spinIntakeMotor = tryGetDcMotor("spinIntakeMotor");
        driveMotor0 = tryGetDcMotor("driveMotor0");
        driveMotor1 = tryGetDcMotor("driveMotor1");
        driveMotor2 = tryGetDcMotor("driveMotor2");
        driveMotor3 = tryGetDcMotor("driveMotor3");

        driveMotors = new DcMotor[]{driveMotor0, driveMotor1, driveMotor2, driveMotor3};

        flywheelServo = tryGetCrServo("flywheelServo");

        if (driveMotor0 != null) driveMotor0.setDirection(DcMotor.Direction.REVERSE); // Left motors
        if (driveMotor2 != null) driveMotor2.setDirection(DcMotor.Direction.REVERSE);
        if (driveMotor1 != null) driveMotor1.setDirection(DcMotor.Direction.FORWARD); // Right motors
        if (driveMotor3 != null) driveMotor3.setDirection(DcMotor.Direction.FORWARD);
        if (spinFlywheelMotor != null) spinFlywheelMotor.setDirection(DcMotorSimple.Direction.REVERSE);

        telemetry.addData("Status", "Initialized");
        telemetry.update();

        waitForStart();

        if (isStopRequested()) return;

        // CONTROL LOOP
        while (opModeIsActive()) {
            telemetry.addData("Status", "Running");
            telemetry.update();
        }
    }
}