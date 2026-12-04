package org.firstinspires.ftc.teamcode.messages;

import com.acmerobotics.roadrunner.PoseVelocity2d;
import com.acmerobotics.roadrunner.PoseVelocity2dDual;
import com.acmerobotics.roadrunner.Time;

public final class DriveCommandMessage {
    public long timestamp;
    public double forward;
    public double side;
    public double turn;

    public DriveCommandMessage(PoseVelocity2dDual<Time> poseVelocity2d) {
        this.timestamp = System.nanoTime();
        this.forward = poseVelocity2d.linearVel.x.value();
        this.side = poseVelocity2d.linearVel.y.value();
        this.turn = poseVelocity2d.angVel.value();
    }

    public DriveCommandMessage(PoseVelocity2d poseVelocity2d) {
        this.timestamp = System.nanoTime();
        this.forward = poseVelocity2d.linearVel.x;
        this.side = poseVelocity2d.linearVel.y;
        this.turn = poseVelocity2d.angVel;
    }
}
