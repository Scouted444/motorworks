package com.motorworks.client;

import com.motorworks.mc.Data;
import com.motorworks.mc.Ids;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.motorworks.CarEntity;
import com.motorworks.CarType;
import com.motorworks.Motorworks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import com.motorworks.Palette;

@Environment(EnvType.CLIENT)
public class CarRenderer extends EntityDraw<CarEntity> {
    static final Identifier TEXTURE = Ids.of("textures/entity/car_atlas.png");

    private final CarType type;
    private final Identifier meshTexture;

    public CarRenderer(EntityRendererProvider.Context context, CarType type) {
        super(context);
        this.type = type;
        this.shadowRadius = type.isBike() ? 0.6f : Math.min(1.6f, Math.max(1.0f, type.width * 0.5f));
        this.meshTexture = switch (type.render) {
            case MESH_TINT, MESH_COLOR -> Ids.of("textures/entity/model/" + type.id + ".png");
            default -> TEXTURE;
        };
    }

    /** The Devices Mod laptop a Police Laptop was made from (empty if it wasn't, or that mod isn't installed). */
    private static net.minecraft.world.item.ItemStack laptopModel(net.minecraft.world.item.ItemStack police) {
        if (!Data.has(police, "Model")) {
            return net.minecraft.world.item.ItemStack.EMPTY;
        }
        Identifier id = Identifier.tryParse(Data.of(police).getStringOr("Model", ""));
        if (id == null || !net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id)) {
            return net.minecraft.world.item.ItemStack.EMPTY;
        }
        return new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id));
    }

    @Override
    void render(CarEntity car, float entityYaw, float tickDelta, PoseStack ms, Layers vcp, int light) {
        ms.pushPose();
        // Ledge climbs ease up instead of popping, and the whole car tilts to follow the ground under its four wheels.
        ms.translate(0.0, Mth.lerp(tickDelta, car.prevStepOffset, car.stepOffset), 0.0);
        ms.rotate(Axis.YP.rotationDegrees(-entityYaw));
        ms.rotate(Axis.XP.rotationDegrees(Mth.lerp(tickDelta, car.prevGroundPitch, car.groundPitch)));
        ms.rotate(Axis.ZP.rotationDegrees(Mth.lerp(tickDelta, car.prevGroundRoll, car.groundRoll)));

        if (type.isMesh()) {
            renderMesh(car, tickDelta, ms, vcp, light);
            ms.popPose();
            return;
        }

        float steer = Mth.lerp(tickDelta, car.prevVisualSteer, car.visualSteer);
        float spin = Mth.lerp(tickDelta, car.prevWheelSpin, car.wheelSpin);
        float roll = Mth.lerp(tickDelta, car.prevBodyRoll, car.bodyRoll);
        float pitch = Mth.lerp(tickDelta, car.prevBodyPitch, car.bodyPitch);

        int sky = net.minecraft.util.LightCoordsUtil.sky(light);
        int block = net.minecraft.util.LightCoordsUtil.block(light);
        boolean lampsOn = Headlights.on(car);

        // Brake lights glow while the car is slowing down (or reversing against the throttle).
        boolean braking = car.getControllingPassenger() != null && car.getMeasuredAcceleration() < -0.008 && car.getMeasuredSpeed() > 0.01;
        Gfx g = new Gfx(ms, vcp, TEXTURE, light, OverlayTexture.NO_OVERLAY, car.getColor(), lampsOn, braking);
        g.reversing = car.getControllingPassenger() != null && car.getGear() < 0;
        g.running = car.getControllingPassenger() != null;
        g.plateStyle = car.getPlateStyle();
        g.setAnimation(car.tickCount + tickDelta, car.getPoliceMode() > 0);   // police light bar: switched with the lights key
        g.setSignals(car.getSignal(), ((car.level().getGameTime() / 8) & 1) == 0);
        int spec = car.getSpec();
        g.literal = type.design != null;
        g.setSpec(com.motorworks.CarSpec.family(com.motorworks.CarSpec.era(spec)), com.motorworks.CarSpec.tint(spec), type.brand.badge);
        boolean seventies = com.motorworks.CarSpec.era(spec) == com.motorworks.CarSpec.SEVENTIES;
        g.setSeventies(seventies && (type == CarType.SEDAN || type == CarType.TAXI || type == CarType.WAGON
                        || type == CarType.SPORTS || type == CarType.HATCH),
                type.design != null ? com.motorworks.CarSpec.family(com.motorworks.CarSpec.era(spec)) == com.motorworks.CarSpec.SEVENTIES : seventies && type != CarType.OFFROAD);

        if (type.straddle() || type.isBoat()) {
            renderTwoWheelOrBoat(car, g, steer, spin, roll, pitch, tickDelta, ms, vcp, light, lampsOn);
            g.finish();
            letterPlates(g, car.getPlate(), PlateScreen.STYLE_COLORS[Math.min(4, car.getPlateStyle())][2], vcp, light);
            ms.popPose();
            return;
        }

        // Wheels stay planted; only the body leans on its suspension.
        CarModels.wheels(g, type, com.motorworks.CarSpec.wheel(spec), steer, spin);

        ms.pushPose();
        ms.translate(0.0f, 0.45f, 0.0f);
        ms.rotate(Axis.XP.rotationDegrees(pitch));
        ms.rotate(Axis.ZP.rotationDegrees(roll));
        ms.translate(0.0f, -0.45f + car.rideOffset() + Mth.lerp(tickDelta, car.prevBodyHeave, car.bodyHeave), 0.0f);   // suspension upgrade: lowered or lifted body
        float[] doors = new float[8];
        for (int i = 0; i < 8; i++) {
            doors[i] = Mth.lerp(tickDelta, car.prevDoorAnim[i], car.doorAnim[i]);
        }
        CarModels.body(g, type, steer, doors);
        if (!type.isBike()) {
            CarModels.fuelCap(g, type, Mth.lerp(tickDelta, car.prevFuelDoorAnim, car.fuelDoorAnim), car.isNozzleIn());
        }
        if (type == CarType.POLICE && !car.getLaptop().isEmpty()) {
            net.minecraft.world.item.ItemStack model = laptopModel(car.getLaptop());
            CarModels.policeLaptop(g, model.isEmpty());              // the boom arm, and the rugged laptop if it has no other
            if (!model.isEmpty()) {                                  // the Devices Mod laptop it was made from, its own model
                float[] t = CarModels.LAPTOP_TRAY;
                ms.pushPose();
                ms.translate(t[0], t[1] - 0.02f, t[2]);
                ms.rotate(Axis.YP.rotationDegrees(t[3] + 180f));    // its keyboard towards the driver
                ms.scale(0.26f, 0.26f, 0.26f);
                ms.translate(0.0, 0.5, 0.0);                         // item models are centred: sit it on the tray
                if (vcp instanceof Batch b) {
                    b.item(model, ms, light);
                }
                ms.popPose();
                g.resume();
            }
        }
        DashScreen.render(car, g, tickDelta);                        // live map / speed / music on the dash displays
        FirstPersonArms.render(car, ms, vcp, light, tickDelta);   // your own arms on the wheel in first person
        ms.popPose();

        // Neon underglow (only while someone's in the driver's seat, and not switched off on the touchscreen).
        int neon = com.motorworks.CarSpec.neon(spec);
        if (neon >= 0 && !com.motorworks.CarSpec.neonOff(spec) && car.getControllingPassenger() != null) {
            float[] w = CarModels.wheelSpec(type);
            g.neonGlow(com.motorworks.Palette.rgb(neon), type.width / 2f - 0.05f, w[3] + w[0] + 0.25f, w[4] - w[0] - 0.25f,
                    0.17f + car.rideOffset());
        }
        g.finish();   // glass last
        letterPlates(g, car.getPlate(), PlateScreen.STYLE_COLORS[Math.min(4, car.getPlateStyle())][2], vcp, light);
        letter(g.signs, "SCHOOL BUS", 0xFF141414, vcp, light);

        ms.popPose();
    }

    /** Time to put the lights on? (World.isNight always says no on the client.) */
    static boolean darkOut(net.minecraft.world.level.Level world) {
        long t = Math.floorMod(world.getDefaultClockTime(), 24000L);
        return world.dimensionType().hasSkyLight() && (t > 12600 && t < 23300 || world.getRainLevel(1f) > 0.8f);
    }

    /** The cockpit floor sits below the waterline: an invisible lid (as vanilla boats use) stops the sea being drawn inside. */
    private static void keepSeaOut(PoseStack ms, Layers vcp, float x, float y, float z0, float z1) {
        com.mojang.blaze3d.vertex.VertexConsumer lid = vcp.getBuffer(RenderTypes.waterMask());
        org.joml.Matrix4f m = ms.last().pose();
        float u = 1 / 16f;
        lid.addVertex(m, -x * u, y * u, z0 * u);
        lid.addVertex(m, -x * u, y * u, z1 * u);
        lid.addVertex(m, x * u, y * u, z1 * u);
        lid.addVertex(m, x * u, y * u, z0 * u);
    }

    /**
     * Motorcycles and the jet ski bank into turns about the ground line (and the bikes pop wheelies about the back
     * tyre); boats sit on the water with their bob and roll. Riders lean with them (see RiderTilt).
     */
    private void renderTwoWheelOrBoat(CarEntity car, Gfx g, float steer, float spin, float roll, float pitch, float tickDelta,
                                      PoseStack ms, Layers vcp, int light, boolean lamps) {
        float lean = Mth.lerp(tickDelta, car.prevBikeLean, car.bikeLean);
        float wheelie = Mth.lerp(tickDelta, car.prevWheelie, car.wheelie);
        ms.pushPose();
        if (type.straddle()) {
            ms.rotate(Axis.ZP.rotationDegrees(-lean));
            float pivotZ = type.isBike() ? BikeModels.geo(type).rz() * CarModels.U : -0.9f;
            ms.translate(0f, 0f, pivotZ);
            ms.rotate(Axis.XP.rotationDegrees(-wheelie));
            ms.translate(0f, 0f, -pivotZ);
        } else {
            ms.translate(0.0f, 0.45f, 0.0f);
            ms.rotate(Axis.XP.rotationDegrees(pitch * 0.5f));
            ms.rotate(Axis.ZP.rotationDegrees(-roll * 0.6f));          // boats bank into the turn
            ms.translate(0.0f, -0.45f, 0.0f);
        }
        float cap = Mth.lerp(tickDelta, car.prevFuelDoorAnim, car.fuelDoorAnim);
        if (type.isBike()) {
            BikeModels.draw(g, type, steer, spin, Mth.lerp(tickDelta, car.prevStandAnim, car.standAnim), cap, lamps);
        } else if (type == CarType.JET_SKI) {
            BoatModels.jetSki(g, steer, lamps);
            CarModels.fuelCap(g, type, cap, car.isNozzleIn());
        } else if (type == CarType.SPEEDBOAT) {
            BoatModels.speedboat(g, steer, car.tickCount * 40f * (float) Math.min(1.0, Math.abs(car.getMeasuredSpeed()) * 4.0 + (car.isVehicle() ? 0.3 : 0.0)), lamps);
            CarModels.fuelCap(g, type, cap, car.isNozzleIn());
        } else if (type == CarType.YACHT) {
            com.motorworks.WalkIn.Room room = com.motorworks.WalkIn.roomOf(car);
            int bit = room == null ? 0 : room.doorBit;
            BoatModels.yacht(g, steer, Mth.lerp(tickDelta, car.prevDoorAnim[bit], car.doorAnim[bit]), lamps);
            CarModels.fuelCap(g, type, cap, car.isNozzleIn());
        } else if (type == CarType.SAILBOAT) {
            float off = car.angleOffWind();
            boolean fromLeft = car.windFromLeft();
            // the boom eases out to leeward: close-hauled it's nearly central, running it's well out
            float boom = (fromLeft ? -1f : 1f) * Math.clamp((off - 25f) * 0.5f, 6f, 75f);
            float vane = com.motorworks.CarEntity.windYaw(car.level()) - car.getViewYRot(tickDelta);
            BoatModels.sailboat(g, steer, boom, !fromLeft, -vane, car.sailDraw, lamps);
            keepSeaOut(ms, vcp, 14.4f, 12.8f, -43.8f, -12f);       // (last: it ends the hull's own draw batch)
        }
        FirstPersonArms.render(car, ms, vcp, light, tickDelta);
        ms.popPose();
    }

    /** Writes the car's registration across every number plate the model drew, in dark letters, sized to fit. */
    private static void letterPlates(Gfx g, String plate, int ink, Layers vcp, int light) {
        letter(g.plates, plate, ink, vcp, light);
    }

    /** Writes text centred across each recorded board (plates, sign boards), sized to fit. */
    private static void letter(java.util.List<Object[]> boards, String plate, int ink, Layers vcp, int light) {
        net.minecraft.client.gui.Font tr = Minecraft.getInstance().font;
        int tw = Math.max(1, tr.width(plate));
        for (Object[] p : boards) {
            float[][] v = (float[][]) p[1];
            int dir = (Integer) p[2];
            float x0 = Float.MAX_VALUE, x1 = -Float.MAX_VALUE, y0 = Float.MAX_VALUE, y1 = -Float.MAX_VALUE, z = 0;
            for (float[] q : v) {
                x0 = Math.min(x0, q[0]); x1 = Math.max(x1, q[0]);
                y0 = Math.min(y0, q[1]); y1 = Math.max(y1, q[1]);
                z = q[2];
            }
            float w = x1 - x0, h = y1 - y0;
            float s = Math.min(w * 0.86f / tw, h * 0.62f / 7f);
            PoseStack ts = new PoseStack();
            ts.mulPose((org.joml.Matrix4f) p[0]);
            ts.translate((x0 + x1) / 2f, (y0 + y1) / 2f - h * 0.06f, z + dir * 0.0015f);
            if (dir < 0) {
                ts.rotate(Axis.YP.rotationDegrees(180f));
            }
            ts.scale(s, -s, s);
            vcp.text(plate, -tw / 2f, -3.5f, ink, ts, light);
        }
    }

    /** Baked imported models: body leans on its suspension, wheels spin and steer; bikes lean as a whole. */
    private void renderMesh(CarEntity car, float tickDelta, PoseStack ms, Layers vcp, int light) {
        MeshModel model = MeshModel.get(type.id);
        if (model == null) {
            return;
        }
        float steer = Mth.lerp(tickDelta, car.prevVisualSteer, car.visualSteer);
        float spin = Mth.lerp(tickDelta, car.prevWheelSpin, car.wheelSpin);
        float roll = Mth.lerp(tickDelta, car.prevBodyRoll, car.bodyRoll);
        float pitch = Mth.lerp(tickDelta, car.prevBodyPitch, car.bodyPitch);

        int tint = type.render == CarType.Render.MESH_TINT ? Palette.rgb(car.getColor()) : 0xFFFFFF;
        int color = car.getColor();

        // Opaque geometry first; glass (if any) in a second pass, because fetching the translucent buffer flushes the first.
        drawModel(model, false, steer, spin, roll, pitch, ms,
                vcp.getBuffer(RenderTypes.entityCutout(meshTexture)), light, tint, color);
        if (model.hasTranslucent) {
            drawModel(model, true, steer, spin, roll, pitch, ms,
                    vcp.getBuffer(RenderTypes.entityTranslucent(meshTexture)), light, tint, color);
        }
    }

    private void drawModel(MeshModel model, boolean translucent, float steer, float spin, float roll, float pitch,
                           PoseStack ms, VertexConsumer vc, int light, int tint, int color) {
        int overlay = OverlayTexture.NO_OVERLAY;
        if (type.isBike()) {
            // Whole machine banks into the turn about its ground line.
            ms.pushPose();
            ms.rotate(Axis.ZP.rotationDegrees(-roll * type.lean));
            drawPart(model, model.parts[0], false, translucent, steer, spin, ms, vc, light, overlay, tint, color);
            for (int i = 1; i < model.parts.length; i++) {
                drawPart(model, model.parts[i], true, translucent, steer, spin, ms, vc, light, overlay, tint, color);
            }
            ms.popPose();
            return;
        }

        for (int i = 1; i < model.parts.length; i++) {
            drawPart(model, model.parts[i], true, translucent, steer, spin, ms, vc, light, overlay, tint, color);
        }
        ms.pushPose();
        ms.translate(0.0f, 0.45f, 0.0f);
        ms.rotate(Axis.XP.rotationDegrees(pitch));
        ms.rotate(Axis.ZP.rotationDegrees(roll * type.lean));
        ms.translate(0.0f, -0.45f, 0.0f);
        model.draw(model.parts[0], translucent, ms, vc, light, overlay, tint, color);
        ms.popPose();
    }

    private static void drawPart(MeshModel model, MeshModel.Part part, boolean wheel, boolean translucent, float steer, float spin,
                                 PoseStack ms, VertexConsumer vc, int light, int overlay, int tint, int color) {
        if (!wheel) {
            model.draw(part, translucent, ms, vc, light, overlay, tint, color);
            return;
        }
        ms.pushPose();
        ms.translate(part.px, part.py, part.pz);
        if (part.steer) {
            ms.rotate(Axis.YP.rotationDegrees(steer));
        }
        ms.rotate(Axis.XP.rotationDegrees(spin));
        ms.translate(-part.px, -part.py, -part.pz);
        model.draw(part, translucent, ms, vc, light, overlay, tint, color);
        ms.popPose();
    }
}
