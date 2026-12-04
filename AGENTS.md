# Agent Workflow & Progress Tracking Guidelines

## GitHub Pull Request Strategy
- All feature additions, bug fixes, and safety improvements should be committed to feature/develop branches.
- Create Pull Requests on GitHub to track development progress and maintain a clean, reviewable history for team members.
- Merge Pull Requests into the target branch (`develop` / `master`) upon verification.

## Emergency Stop (E-STOP) & Null Pointer Safety Rules
- **Hardware Safety:** Wrap `hardwareMap` calls in safe initialization logic (e.g. `Optional` / `try-catch`) so missing or unplugged hardware will display warnings rather than crashing the FTC Robot Controller app with a `NullPointerException`.
- **Thread Safety:** Background tasks (such as `ScheduledExecutorService` in `Recorder`) must check for null values (`if (future != null)`) before calling `.cancel()` or reading uninitialized arrays.

## Key Robot Components & OpModes
- **`TestOP.java`**: Driver controls, intake feeder, flywheel speed persistence, and CRServo angle presets.
- **`RecordPlaybackOP.java`**: Real-time driver input recording and autonomous playback.
- **`RobotControl.java`**: Centralized robot hardware abstraction layer.
- **`TankDrive.java`**: Road Runner 1.0 trajectory follower and localizer.
