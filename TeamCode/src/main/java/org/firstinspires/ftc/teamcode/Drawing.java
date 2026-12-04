package org.firstinspires.ftc.teamcode;

import com.acmerobotics.dashboard.canvas.Canvas;
import com.acmerobotics.roadrunner.Pose2d;
import com.acmerobotics.roadrunner.Vector2d;

public final class Drawing {
    private Drawing() {}

    public static void drawRobot(Canvas c, Pose2d t) {
        final double RADIUS = 9;
        c.strokeCircle(t.position.x, t.position.y, RADIUS);
        Vector2d halfv = t.heading.vec().times(RADIUS);
        Vector2d p1 = t.position.plus(halfv);
        c.strokeLine(t.position.x, t.position.y, p1.x, p1.y);
    }
}
