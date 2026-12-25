package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.CarType;
import com.motorworks.Motorworks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import com.motorworks.Palette;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

@Environment(EnvType.CLIENT)
public class CarRenderer extends EntityRenderer<CarEntity> {
    static final Identifier TEXTURE = new Identifier(Motorworks.MOD_ID, "textures/entity/car_atlas.png");

    private final CarType type;
    private final Identifier meshTexture;

    public CarRenderer(EntityRendererFactory.Context context, CarType type) {
        super(context);
        this.type = type;
        this.shadowRadius = type.isBike() ? 0.6f : Math.min(1.6f, Math.max(1.0f, type.width * 0.5f));
        this.meshTexture = switch (type.render) {
            case MESH_TINT, MESH_COLOR -> new Identifier(Motorworks.MOD_ID, "textures/entity/model/" + type.id + ".png");
            default -> TEXTURE;
        };
    }

    /** The Devices Mod laptop a Police Laptop was made from (empty if it wasn't, or that mod isn't installed). */
    private static net.minecraft.item.ItemStack laptopModel(net.minecraft.item.ItemStack police) {
        if (police.getNbt() == null || !police.getNbt().contains("Model")) {
            return net.minecraft.item.ItemStack.EMPTY;
        }
        Identifier id = Identifier.tryParse(police.getNbt().getString("Model"));
        if (id == null || !net.minecraft.registry.Registries.ITEM.containsId(id)) {
            return net.minecraft.item.ItemStack.EMPTY;
        }
        return new net.minecraft.item.ItemStack(net.minecraft.registry.Registries.ITEM.get(id));
    }

    @Override
    public Identifier getTexture(CarEntity car) {
        return type.isMesh() ? meshTexture : TEXTURE;
    }

    @Override
    public void render(CarEntity car, float entityYaw, float tickDelta, MatrixStack ms, VertexConsumerProvider vcp, int light) {
        ms.push();
        // Ledge climbs ease up instead of popping, and the whole car tilts to follow the ground under its four wheels.
        ms.translate(0.0, MathHelper.lerp(tickDelta, car.prevStepOffset, car.stepOffset), 0.0);
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-entityYaw));
        ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(MathHelper.lerp(tickDelta, car.prevGroundPitch, car.groundPitch)));
        ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.lerp(tickDelta, car.prevGroundRoll, car.groundRoll)));

        if (type.isMesh()) {
            renderMesh(car, tickDelta, ms, vcp, light);
            ms.pop();
            super.render(car, entityYaw, tickDelta, ms, vcp, light);
            return;
        }

        float steer = MathHelper.lerp(tickDelta, car.prevVisualSteer, car.visualSteer);
        float spin = MathHelper.lerp(tickDelta, car.prevWheelSpin, car.wheelSpin);
        float roll = MathHelper.lerp(tickDelta, car.prevBodyRoll, car.bodyRoll);
        float pitch = MathHelper.lerp(tickDelta, car.prevBodyPitch, car.bodyPitch);

        int sky = LightmapTextureManager.getSkyLightCoordinates(light);
        int block = LightmapTextureManager.getBlockLightCoordinates(light);
        boolean lampsOn = Headlights.on(car);

        // Brake lights glow while the car is slowing down (or reversing against the throttle).
        boolean braking = car.getControllingPassenger() != null && car.getMeasuredAcceleration() < -0.008 && car.getMeasuredSpeed() > 0.01;
        Gfx g = new Gfx(ms, vcp, TEXTURE, light, OverlayTexture.DEFAULT_UV, car.getColor(), lampsOn, braking);
        g.reversing = car.getControllingPassenger() != null && car.getGear() < 0;
        g.running = car.getControllingPassenger() != null;
        g.plateStyle = car.getPlateStyle();
        g.setAnimation(car.age + tickDelta, car.getPoliceMode() > 0);   // police light bar: switched with the lights key
        g.setSignals(car.getSignal(), ((car.getWorld().getTime() / 8) & 1) == 0);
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
            ms.pop();
            super.render(car, entityYaw, tickDelta, ms, vcp, light);
            return;
        }

        // Wheels stay planted; only the body leans on its suspension.
        CarModels.wheels(g, type, com.motorworks.CarSpec.wheel(spec), steer, spin);

        ms.push();
        ms.translate(0.0f, 0.45f, 0.0f);
        ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitch));
        ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(roll));
        ms.translate(0.0f, -0.45f + car.rideOffset() + MathHelper.lerp(tickDelta, car.prevBodyHeave, car.bodyHeave), 0.0f);   // suspension upgrade: lowered or lifted body
        float[] doors = new float[8];
        for (int i = 0; i < 8; i++) {
            doors[i] = MathHelper.lerp(tickDelta, car.prevDoorAnim[i], car.doorAnim[i]);
        }
        CarModels.body(g, type, steer, doors);
        if (!type.isBike()) {
            CarModels.fuelCap(g, type, MathHelper.lerp(tickDelta, car.prevFuelDoorAnim, car.fuelDoorAnim), car.isNozzleIn());
        }
        if (type == CarType.POLICE && !car.getLaptop().isEmpty()) {
            net.minecraft.item.ItemStack model = laptopModel(car.getLaptop());
            CarModels.policeLaptop(g, model.isEmpty());              // the boom arm, and the rugged laptop if it has no other
            if (!model.isEmpty()) {                                  // the Devices Mod laptop it was made from, its own model
                float[] t = CarModels.LAPTOP_TRAY;
                ms.push();
                ms.translate(t[0], t[1] - 0.02f, t[2]);
                ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(t[3] + 180f));    // its keyboard towards the driver
                ms.scale(0.26f, 0.26f, 0.26f);
                ms.translate(0.0, 0.5, 0.0);                         // item models are centred: sit it on the tray
                MinecraftClient.getInstance().getItemRenderer().renderItem(model, ModelTransformationMode.NONE,
                        light, OverlayTexture.DEFAULT_UV, ms, vcp, car.getWorld(), car.getId());
                ms.pop();
                g.resume();
            }
        }
        DashScreen.render(car, g, tickDelta);                        // live map / speed / music on the dash displays
        FirstPersonArms.render(car, ms, vcp, light, tickDelta);   // your own arms on the wheel in first person
        ms.pop();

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

        ms.pop();
        super.render(car, entityYaw, tickDelta, ms, vcp, light);
    }

    /** Time to put the lights on? (World.isNight always says no on the client.) */
    static boolean darkOut(net.minecraft.world.World world) {
        long t = Math.floorMod(world.getTimeOfDay(), 24000L);
        return world.getDimension().hasSkyLight() && (t > 12600 && t < 23300 || world.getRainGradient(1f) > 0.8f);
    }

    /** The cockpit floor sits below the waterline: an invisible lid (as vanilla boats use) stops the sea being drawn inside. */
    private static void keepSeaOut(MatrixStack ms, VertexConsumerProvider vcp, float x, float y, float z0, float z1) {
        net.minecraft.client.render.VertexConsumer lid = vcp.getBuffer(net.minecraft.client.render.RenderLayer.getWaterMask());
        org.joml.Matrix4f m = ms.peek().getPositionMatrix();
        float u = 1 / 16f;
        lid.vertex(m, -x * u, y * u, z0 * u).next();
        lid.vertex(m, -x * u, y * u, z1 * u).next();
        lid.vertex(m, x * u, y * u, z1 * u).next();
        lid.vertex(m, x * u, y * u, z0 * u).next();
    }

    /**
     * Motorcycles and the jet ski bank into turns about the ground line (and the bikes pop wheelies about the back
     * tyre); boats sit on the water with their bob and roll. Riders lean with them (see RiderTilt).
     */
    private void renderTwoWheelOrBoat(CarEntity car, Gfx g, float steer, float spin, float roll, float pitch, float tickDelta,
                                      MatrixStack ms, VertexConsumerProvider vcp, int light, boolean lamps) {
        float lean = MathHelper.lerp(tickDelta, car.prevBikeLean, car.bikeLean);
        float wheelie = MathHelper.lerp(tickDelta, car.prevWheelie, car.wheelie);
        ms.push();
        if (type.straddle()) {
            ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-lean));
            float pivotZ = type.isBike() ? BikeModels.geo(type).rz() * CarModels.U : -0.9f;
            ms.translate(0f, 0f, pivotZ);
            ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-wheelie));
            ms.translate(0f, 0f, -pivotZ);
        } else {
            ms.translate(0.0f, 0.45f, 0.0f);
            ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitch * 0.5f));
            ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-roll * 0.6f));          // boats bank into the turn
            ms.translate(0.0f, -0.45f, 0.0f);
        }
        float cap = MathHelper.lerp(tickDelta, car.prevFuelDoorAnim, car.fuelDoorAnim);
        if (type.isBike()) {
            BikeModels.draw(g, type, steer, spin, MathHelper.lerp(tickDelta, car.prevStandAnim, car.standAnim), cap, lamps);
        } else if (type == CarType.JET_SKI) {
            BoatModels.jetSki(g, steer, lamps);
            CarModels.fuelCap(g, type, cap, car.isNozzleIn());
        } else if (type == CarType.SPEEDBOAT) {
            BoatModels.speedboat(g, steer, car.age * 40f * (float) Math.min(1.0, Math.abs(car.getMeasuredSpeed()) * 4.0 + (car.hasPassengers() ? 0.3 : 0.0)), lamps);
            CarModels.fuelCap(g, type, cap, car.isNozzleIn());
        } else if (type == CarType.YACHT) {
            com.motorworks.WalkIn.Room room = com.motorworks.WalkIn.roomOf(car);
            int bit = room == null ? 0 : room.doorBit;
            BoatModels.yacht(g, steer, MathHelper.lerp(tickDelta, car.prevDoorAnim[bit], car.doorAnim[bit]), lamps);
            CarModels.fuelCap(g, type, cap, car.isNozzleIn());
        } else if (type == CarType.SAILBOAT) {
            float off = car.angleOffWind();
            boolean fromLeft = car.windFromLeft();
            // the boom eases out to leeward: close-hauled it's nearly central, running it's well out
            float boom = (fromLeft ? -1f : 1f) * MathHelper.clamp((off - 25f) * 0.5f, 6f, 75f);
            float vane = com.motorworks.CarEntity.windYaw(car.getWorld()) - car.getYaw(tickDelta);
            BoatModels.sailboat(g, steer, boom, !fromLeft, -vane, car.sailDraw, lamps);
            keepSeaOut(ms, vcp, 14.4f, 12.8f, -43.8f, -12f);       // (last: it ends the hull's own draw batch)
        }
        FirstPersonArms.render(car, ms, vcp, light, tickDelta);
        ms.pop();
    }

    /** Writes the car's registration across every number plate the model drew, in dark letters, sized to fit. */
    private static void letterPlates(Gfx g, String plate, int ink, VertexConsumerProvider vcp, int light) {
        letter(g.plates, plate, ink, vcp, light);
    }

    /** Writes text centred across each recorded board (plates, sign boards), sized to fit. */
    private static void letter(java.util.List<Object[]> boards, String plate, int ink, VertexConsumerProvider vcp, int light) {
        net.minecraft.client.font.TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        int tw = Math.max(1, tr.getWidth(plate));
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
            MatrixStack ts = new MatrixStack();
            ts.multiplyPositionMatrix((org.joml.Matrix4f) p[0]);
            ts.translate((x0 + x1) / 2f, (y0 + y1) / 2f - h * 0.06f, z + dir * 0.0015f);
            if (dir < 0) {
                ts.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f));
            }
            ts.scale(s, -s, s);
            tr.draw(plate, -tw / 2f, -3.5f, ink, false, ts.peek().getPositionMatrix(), vcp,
                    net.minecraft.client.font.TextRenderer.TextLayerType.POLYGON_OFFSET, 0, light);
        }
    }

    /** Baked imported models: body leans on its suspension, wheels spin and steer; bikes lean as a whole. */
    private void renderMesh(CarEntity car, float tickDelta, MatrixStack ms, VertexConsumerProvider vcp, int light) {
        MeshModel model = MeshModel.get(type.id);
        if (model == null) {
            return;
        }
        float steer = MathHelper.lerp(tickDelta, car.prevVisualSteer, car.visualSteer);
        float spin = MathHelper.lerp(tickDelta, car.prevWheelSpin, car.wheelSpin);
        float roll = MathHelper.lerp(tickDelta, car.prevBodyRoll, car.bodyRoll);
        float pitch = MathHelper.lerp(tickDelta, car.prevBodyPitch, car.bodyPitch);

        int tint = type.render == CarType.Render.MESH_TINT ? Palette.rgb(car.getColor()) : 0xFFFFFF;
        int color = car.getColor();

        // Opaque geometry first; glass (if any) in a second pass, because fetching the translucent buffer flushes the first.
        drawModel(model, false, steer, spin, roll, pitch, ms,
                vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(meshTexture)), light, tint, color);
        if (model.hasTranslucent) {
            drawModel(model, true, steer, spin, roll, pitch, ms,
                    vcp.getBuffer(RenderLayer.getEntityTranslucent(meshTexture)), light, tint, color);
        }
    }

    private void drawModel(MeshModel model, boolean translucent, float steer, float spin, float roll, float pitch,
                           MatrixStack ms, VertexConsumer vc, int light, int tint, int color) {
        int overlay = OverlayTexture.DEFAULT_UV;
        if (type.isBike()) {
            // Whole machine banks into the turn about its ground line.
            ms.push();
            ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-roll * type.lean));
            drawPart(model, model.parts[0], false, translucent, steer, spin, ms, vc, light, overlay, tint, color);
            for (int i = 1; i < model.parts.length; i++) {
                drawPart(model, model.parts[i], true, translucent, steer, spin, ms, vc, light, overlay, tint, color);
            }
            ms.pop();
            return;
        }

        for (int i = 1; i < model.parts.length; i++) {
            drawPart(model, model.parts[i], true, translucent, steer, spin, ms, vc, light, overlay, tint, color);
        }
        ms.push();
        ms.translate(0.0f, 0.45f, 0.0f);
        ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitch));
        ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(roll * type.lean));
        ms.translate(0.0f, -0.45f, 0.0f);
        model.draw(model.parts[0], translucent, ms, vc, light, overlay, tint, color);
        ms.pop();
    }

    private static void drawPart(MeshModel model, MeshModel.Part part, boolean wheel, boolean translucent, float steer, float spin,
                                 MatrixStack ms, VertexConsumer vc, int light, int overlay, int tint, int color) {
        if (!wheel) {
            model.draw(part, translucent, ms, vc, light, overlay, tint, color);
            return;
        }
        ms.push();
        ms.translate(part.px, part.py, part.pz);
        if (part.steer) {
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(steer));
        }
        ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(spin));
        ms.translate(-part.px, -part.py, -part.pz);
        model.draw(part, translucent, ms, vc, light, overlay, tint, color);
        ms.pop();
    }
}
