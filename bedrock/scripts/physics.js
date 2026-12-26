// The same driving model as the Java mod (CarPhysics.java): two axles on tyres that can only push so hard.
// Blocks, ticks and radians. Positive = left.
const G = 0.0245, AIR_DRAG = 0.0015, ROLLING = 0.002, STEPS = 4;
export const clamp = (v, lo, hi) => (v < lo ? lo : v > hi ? hi : v);
const deg = (r) => (r * 180) / Math.PI, rad = (d) => (d * Math.PI) / 180, sq = (x) => x * x;
function tyre(alpha) {
  const x = Math.abs(alpha) / 0.14;
  const f = x < 1 ? x * (1.5 - 0.5 * x * x) : 0.86 + 0.14 / (1 + (x - 1) * (x - 1) * 1.6);
  return alpha < 0 ? -f : f;
}
export class CarPhysics {
  constructor(s) {
    this.maxSpeed = s.v; this.accel = s.a; this.brake = s.b * 0.88; this.wheelbase = s.w;
    this.grip = 0.026 + 0.014 * (Math.min(1.9, s.v) - 0.9);
    this.driveFront = s.F; this.stability = [0.35, 0.65, 0.9, 0.05][s.y]; this.abs = s.y === 1 || s.y === 2; this.bike = !!s.k;
    this.gripFront = this.gripRear = 1; this.drag = 0; this.slope = 0; this.towing = 0;
    this.speed = this.slide = this.yawRate = this.steer = 0; this.rearSlip = this.wheelspin = this.lastAccel = 0;
  }
  rest() { this.speed = this.slide = this.yawRate = this.lastAccel = this.rearSlip = this.wheelspin = 0; }
  resistance(v) { return v * Math.abs(v) * AIR_DRAG + v * (ROLLING + this.drag); }
  tick(engine, pedal, steerIn, handbrake) {
    const before = this.speed, mass = 1 + this.towing, mu = (this.gripFront + this.gripRear) / 2;
    const traction = ((0.038 + 0.3 * this.accel) * this.grip) / 0.032, v = Math.abs(this.speed);
    const ideal = deg(Math.atan((this.wheelbase * this.grip * this.gripFront) / Math.max(v * v, 1e-4)));
    const lock = Math.min(36, ideal * 0.95 + 5.5);
    let target = steerIn * lock;
    if (!this.bike && v > 0.2 && this.speed > 0) {                    // the front wheels caster into a slide by themselves
      const tail = deg(Math.atan2(this.slide - (this.yawRate * this.wheelbase) / 2, v));
      const extra = Math.max(0, Math.abs(tail) - 5) * Math.sign(tail);
      target += clamp(extra, -30, 30) * (0.75 + 0.15 * this.stability);
    }
    const rate = (steerIn === 0 ? 8 : 5) + Math.max(0, 0.6 - v) * 3;
    this.steer += clamp(clamp(target, -40, 40) - this.steer, -rate, rate);
    const driven = this.driveFront * this.gripFront + (1 - this.driveFront) * this.gripRear;
    const want = engine / mass, cap = traction * (0.12 + 0.88 * driven);
    this.wheelspin = Math.abs(want) > cap ? Math.min(1, Math.abs(want) / cap - 1 + 0.25) : 0;
    const drive = clamp(want, -cap, cap), useDrive = Math.min(1, Math.abs(want) / cap);
    let stop = (pedal * this.brake * mu) / (1 + this.towing * 0.7);
    const locked = pedal > 0.9 && !this.abs && v > 0.25;
    if (locked) stop *= 0.82;
    if (handbrake) stop += this.brake * 0.22 * this.gripRear;
    const useBrake = clamp(stop / (this.brake * Math.max(mu, 0.1)), 0, 1);
    const transfer = clamp(this.lastAccel * 1.6, -0.09, 0.06), loadF = 0.5 - transfer, loadR = 0.5 + transfer;
    const latF = Math.sqrt(1 - sq(0.75 * Math.max(useBrake, useDrive * this.driveFront))) * (locked ? 0.45 : 1);
    const spinLoss = (1 - 0.62 * this.stability) * (1 - this.driveFront);
    const latR = Math.sqrt(1 - sq(clamp(Math.max(useBrake * 0.6, useDrive * spinLoss * 0.86), 0, 0.9)));
    const half = this.wheelbase / 2, dt = 1 / STEPS, blend = this.bike ? 0 : clamp((v - 0.12) / 0.22, 0, 1), inertia = half * half * 1.05;
    let aF = 0, aR = 0;
    for (let i = 0; i < STEPS; i++) {
      this.speed += (drive - this.resistance(this.speed) + G * Math.sin(this.slope) * 0.9) * dt;
      if (stop > 0) this.speed = this.speed > 0 ? Math.max(0, this.speed - stop * dt) : Math.min(0, this.speed + stop * dt);
      const st = rad(this.steer), most = (this.grip * (this.gripFront * 1.04) * latF) / Math.max(Math.abs(this.speed), 0.02);
      const railYaw = clamp((this.speed * Math.tan(st)) / this.wheelbase, -most, most);
      if (blend < 1) {
        const k = (1 - blend) * 0.6, pull = this.grip * 0.9 * Math.min(this.gripFront, this.gripRear) * dt + 0.02 * dt;
        this.yawRate += (railYaw - this.yawRate) * k;
        this.slide += clamp((this.bike ? 0 : railYaw * half * 0.6) - this.slide, -pull, pull) * (this.bike ? 2.2 : 1);
      }
      if (blend > 0) {
        const fwd = Math.max(Math.abs(this.speed), 0.1), dir = this.speed < 0 ? -1 : 1;
        aF = Math.atan2(this.slide + this.yawRate * half, fwd) - st * dir;
        aR = Math.atan2(this.slide - this.yawRate * half, fwd);
        const fF = -tyre(aF) * this.grip * this.gripFront * loadF * latF;
        let fR = -tyre(aR) * this.grip * this.gripRear * loadR * latR * (1.06 + 0.1 * this.stability);
        if (handbrake) {
          const rv = this.slide - this.yawRate * half, rs = Math.hypot(rv, this.speed);
          fR = rs > 0.02 ? ((-this.grip * this.gripRear * loadR * 0.62 * rv) / rs) * 1.25 : 0;
        }
        const ay = (fF * Math.cos(st) + fR) * blend, turn = (((fF * Math.cos(st) - fR) * half) / inertia) * blend;
        this.slide += (ay - this.speed * this.yawRate) * dt;
        this.speed += this.slide * this.yawRate * dt - Math.abs(fF * Math.sin(st)) * dt * 0.55 * Math.sign(this.speed);
        this.yawRate += turn * dt;
        this.yawRate *= 1 - (0.018 + 0.045 * this.stability) * dt * (handbrake ? 0.4 : 1);
        if (Math.abs(aR) > 0.9) this.yawRate *= 1 - 0.18 * dt;
      }
    }
    if (this.bike) this.slide *= 0.8;
    this.rearSlip = blend * clamp((Math.abs(aR) - 0.14) / 0.24, 0, 1);
    if (locked || (handbrake && v > 0.15)) this.rearSlip = Math.max(this.rearSlip, 0.7);
    this.lastAccel = this.lastAccel * 0.5 + (this.speed - before) * 0.5;
  }
}
