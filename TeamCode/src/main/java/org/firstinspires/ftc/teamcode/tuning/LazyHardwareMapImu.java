package org.firstinspires.ftc.teamcode.tuning;

import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.IMU;

public final class LazyHardwareMapImu implements LazyImu {
    private final HardwareMap hardwareMap;
    private final String name;
    private final RevHubOrientationOnRobot orientation;
    private IMU imu;

    public LazyHardwareMapImu(HardwareMap hardwareMap, String name, RevHubOrientationOnRobot orientation) {
        this.hardwareMap = hardwareMap;
        this.name = name;
        this.orientation = orientation;
    }

    @Override
    public IMU get() {
        if (imu == null) {
            imu = hardwareMap.get(IMU.class, name);
            imu.initialize(new IMU.Parameters(orientation));
        }
        return imu;
    }
}
