package org.firstinspires.ftc.teamcode.messages;

import com.acmerobotics.roadrunner.ftc.PositionVelocityPair;
import java.util.List;

public final class TankLocalizerInputsMessage {
    public long timestamp;
    public List<PositionVelocityPair> left;
    public List<PositionVelocityPair> right;

    public TankLocalizerInputsMessage(List<PositionVelocityPair> left, List<PositionVelocityPair> right) {
        this.timestamp = System.nanoTime();
        this.left = left;
        this.right = right;
    }
}
