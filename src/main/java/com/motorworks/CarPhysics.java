package com.motorworks;

/**
 * How a car moves on the ground: two axles on tyres. Each tyre can only push so hard, however it's asked to (turning,
 * braking and accelerating all come out of the same budget), so cars understeer when you ask too much of the front,
 * slide the tail when you ask too much of the back, and drift on the handbrake.
 *
 * Knows nothing about the game: {@link CarEntity} feeds it the pedals and the ground and applies the result. Units are
 * blocks, ticks and radians (1 block/tick = 72 km/h; gravity is about 0.0245 blocks/tick^2 in real-world terms).
 */
public final class CarPhysics {
    /** One real g, for slopes and weight transfer. (The game's own falling is faster than this.) */
    public static final double G = 0.0245;
    private static final double AIR_DRAG = 0.0015;      // quadratic, per tick
    private static final double ROLLING = 0.002;        // per tick
    private static final int STEPS = 4;

    /** The car's own numbers. */
    public double maxSpeed = 1.1, accel = 0.04, brake = 0.065, wheelbase = 2.64;
    /** Sideways grip on good tarmac, blocks/tick^2. */
    public double grip = 0.027;
    /** Share of the drive that goes to the front wheels: 0 rear-wheel drive, 1 front-wheel drive. */
    public double driveFront;
    /** 0 = tail-happy old car, 1 = modern stability control. */
    public double stability = 0.6;
    /** Locks its wheels when you stamp on the brakes (nothing before the 90s had ABS). */
    public boolean abs = true;
    /** Two wheels: never slides, just runs out of lean. */
    public boolean bike;

    // ---- what's under it this tick
    public double gripFront = 1, gripRear = 1, drag, slope;
    /** Extra weight on the hook, as a fraction of the car's own. */
    public double towing;

    // ---- how it's moving: forwards, to the left, and turning (left = positive)
    public double speed, slide, yawRate;
    /** Front wheel angle, degrees, positive = left. */
    public double steer;
    /** Results of the last tick: how hard each axle is sliding (0 gripping .. 1 fully gone) and the driven wheels' spin. */
    public double frontSlip, rearSlip, wheelspin, lastAccel;

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : Math.min(v, hi);
    }

    /** Drag and rolling resistance at a speed (so cruise control can cancel it exactly). */
    public double resistance(double v) {
        return v * Math.abs(v) * AIR_DRAG + v * (ROLLING + drag);
    }

    /** Tyre force for a slip angle, as a share of what the tyre can do: builds up, peaks around 8 degrees, then lets go a bit. */
    private static double tyre(double alpha) {
        double x = Math.abs(alpha) / 0.14;
        double f = x < 1 ? x * (1.5 - 0.5 * x * x) : 0.86 + 0.14 / (1 + (x - 1) * (x - 1) * 1.6);
        return Math.copySign(f, alpha);
    }

    /**
     * One tick.
     *
     * @param engine    engine force wanted, blocks/tick^2 (negative = reverse gear)
     * @param pedal     brake pedal 0..1
     * @param steerIn   steering input -1..1, positive = left
     * @param handbrake rear wheels locked
     */
    public void tick(double engine, double pedal, double steerIn, boolean handbrake) {
        double before = speed;
        double mass = 1 + towing;
        double mu = (gripFront + gripRear) / 2;
        double traction = (0.038 + 0.30 * accel) * grip / 0.032;    // what the driven wheels can put down on good tarmac

        // ---- steering: at any speed, full lock is about as much as the front tyres can use
        double v = Math.abs(speed);
        double ideal = Math.toDegrees(Math.atan(wheelbase * grip * gripFront / Math.max(v * v, 1e-4)));
        double lock = Math.min(36.0, ideal * 0.95 + 5.5);
        double target = steerIn * lock;
        if (!bike && v > 0.2 && speed > 0) {
            // the front wheels caster into a slide by themselves, like letting the wheel run through your hands
            double tail = Math.toDegrees(Math.atan2(slide - yawRate * wheelbase / 2, v));
            double extra = Math.copySign(Math.max(0, Math.abs(tail) - 5.0), tail);
            target += clamp(extra, -30, 30) * (0.75 + 0.15 * stability);
        }
        double rate = (steerIn == 0 ? 8.0 : 5.0) + Math.max(0, 0.6 - v) * 3;
        steer += clamp(clamp(target, -40, 40) - steer, -rate, rate);

        // ---- pedals: along the car
        double driven = driveFront * gripFront + (1 - driveFront) * gripRear;
        double want = engine / mass;
        double cap = traction * (0.12 + 0.88 * driven);
        wheelspin = Math.abs(want) > cap ? Math.min(1, Math.abs(want) / cap - 1 + 0.25) : 0;
        double drive = clamp(want, -cap, cap);
        double useDrive = Math.min(1, Math.abs(want) / cap);
        double stop = pedal * brake * mu / (1 + towing * 0.7);
        boolean locked = pedal > 0.9 && !abs && v > 0.25;
        if (locked) {
            stop *= 0.82;                                           // skidding wheels stop you slower
        }
        if (handbrake) {
            stop += brake * 0.22 * gripRear;
        }
        double useBrake = clamp(stop / (brake * Math.max(mu, 0.1)), 0, 1);

        double transfer = clamp(lastAccel * 1.6, -0.09, 0.06);      // braking leans on the front tyres, power on the back
        double loadF = 0.5 - transfer, loadR = 0.5 + transfer;
        double latF = Math.sqrt(1 - sq(0.75 * Math.max(useBrake, useDrive * driveFront))) * (locked ? 0.45 : 1);
        double spinLoss = (1 - 0.62 * stability) * (1 - driveFront);
        double latR = Math.sqrt(1 - sq(clamp(Math.max(useBrake * 0.6, useDrive * spinLoss * 0.86), 0, 0.9)));

        double half = wheelbase / 2, dt = 1.0 / STEPS;
        double blend = bike ? 0 : clamp((v - 0.12) / 0.22, 0, 1);    // tyres need speed to work with: crawl on rails below that
        double inertia = half * half * 1.05;
        double aF = 0, aR = 0;
        for (int i = 0; i < STEPS; i++) {
            // along the car
            double roll = resistance(speed);
            double accelNow = drive - roll + G * Math.sin(slope) * 0.9;
            speed += accelNow * dt;
            if (stop > 0) {
                speed = speed > 0 ? Math.max(0, speed - stop * dt) : Math.min(0, speed + stop * dt);
            }

            double st = Math.toRadians(steer);
            // on rails: the back axle follows, the front points the way
            double railYaw = speed * Math.tan(st) / wheelbase;
            double most = grip * (gripFront * 1.04) * latF / Math.max(Math.abs(speed), 0.02);
            railYaw = clamp(railYaw, -most, most);
            if (blend < 1) {
                double k = (1 - blend) * 0.6;
                double pull = grip * 0.9 * Math.min(gripFront, gripRear) * dt + 0.02 * dt;
                yawRate += (railYaw - yawRate) * k;
                double rest = bike ? 0 : railYaw * half * 0.6;
                slide += clamp((rest - slide), -pull, pull) * (bike ? 2.2 : 1);
            }
            if (blend > 0) {
                double fwd = Math.max(Math.abs(speed), 0.10), dir = speed < 0 ? -1 : 1;
                aF = Math.atan2(slide + yawRate * half, fwd) - st * dir;
                aR = Math.atan2(slide - yawRate * half, fwd);
                double fF = -tyre(aF) * grip * gripFront * loadF * latF;
                double fR = -tyre(aR) * grip * gripRear * loadR * latR * (1.06 + 0.10 * stability);
                if (handbrake) {                                    // locked: it drags straight back along its own path
                    double rv = slide - yawRate * half, rs = Math.hypot(rv, speed);
                    fR = rs > 0.02 ? -grip * gripRear * loadR * 0.62 * rv / rs * 1.25 : 0;
                }
                double ay = (fF * Math.cos(st) + fR) * blend;
                double turn = (fF * Math.cos(st) - fR) * half / inertia * blend;
                slide += (ay - speed * yawRate) * dt;
                double fromSlide = slide * yawRate * dt;
                speed += fromSlide - Math.abs(fF * Math.sin(st)) * dt * 0.55 * Math.signum(speed);
                yawRate += turn * dt;
                yawRate *= 1 - (0.018 + 0.045 * stability) * dt * (handbrake ? 0.4 : 1);
                if (Math.abs(aR) > 0.9) {                           // nearly sideways: don't let it whip right round
                    yawRate *= 1 - 0.18 * dt;
                }
            }
        }
        if (bike) {
            slide *= 0.8;
        }
        frontSlip = blend * clamp((Math.abs(aF) - 0.15) / 0.22, 0, 1);
        rearSlip = blend * clamp((Math.abs(aR) - 0.14) / 0.24, 0, 1);
        if (locked || handbrake && v > 0.15) {
            rearSlip = Math.max(rearSlip, 0.7);
        }
        lastAccel = lastAccel * 0.5 + (speed - before) * 0.5;
    }

    private static double sq(double x) {
        return x * x;
    }

    /** Parked: everything stops. */
    public void rest() {
        speed = slide = yawRate = lastAccel = 0;
        frontSlip = rearSlip = wheelspin = 0;
    }
}
