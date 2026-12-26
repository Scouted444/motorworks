package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.CarSpec;
import com.motorworks.CarType;
import com.motorworks.Palette;
import com.motorworks.fuel.Fuel;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** The diagnostic scanner's read-out: a rugged handheld with a green LCD. */
@Environment(EnvType.CLIENT)
public class ScannerScreen extends Screen {
    private static final int W = 232, H = 178;
    private static final int LCD = 0xFF9DB08A, SEG = 0xFF1C2A1A, DIM = 0xFF55694A, CASE = 0xFF33363C, CASE_HI = 0xFF474B53, CASE_LO = 0xFF1F2125, GRIP = 0xFFC98A1C;
    private final CarEntity car;

    public ScannerScreen(CarEntity car) {
        super(Text.literal("Diagnostic scanner"));
        this.car = car;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        if (car.isRemoved()) {
            close();
            return;
        }
        int x = (width - W) / 2, y = (height - H) / 2;
        // the rubber bumpers, the case and the screen
        ctx.fill(x - 5, y - 5, x + 26, y + 26, GRIP);
        ctx.fill(x + W - 26, y - 5, x + W + 5, y + 26, GRIP);
        ctx.fill(x - 5, y + H - 26, x + 26, y + H + 5, GRIP);
        ctx.fill(x + W - 26, y + H - 26, x + W + 5, y + H + 5, GRIP);
        ctx.fill(x, y, x + W, y + H, CASE_LO);
        ctx.fill(x, y, x + W - 2, y + H - 2, CASE_HI);
        ctx.fill(x + 2, y + 2, x + W - 2, y + H - 2, CASE);
        ctx.fill(x + 9, y + 9, x + W - 9, y + H - 21, CASE_LO);
        ctx.fill(x + 11, y + 11, x + W - 11, y + H - 23, LCD);

        CarType t = car.getCarType();
        int spec = car.getSpec(), lx = x + 17, y1 = y + 17;
        ctx.drawText(textRenderer, textRenderer.trimToWidth(car.modelText().getString(), W - 34), lx, y1, SEG, false);
        String kind = t.design != null ? t.design.segmentName() + ", " + t.brand.country : CarSpec.ERA_NAMES[CarSpec.era(spec)] + " model";
        ctx.drawText(textRenderer, kind, lx, y1 + 11, DIM, false);
        ctx.fill(lx, y1 + 22, x + W - 17, y1 + 23, SEG);

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Plate", car.getPlate()});
        rows.add(new String[]{"Paint", Palette.NAMES[car.getColor()]});
        rows.add(new String[]{"Top speed", ClientPrefs.speed(car.maxSpeed()) + " " + ClientPrefs.unit()});
        rows.add(new String[]{"Engine", CarSpec.engine(spec) == 0 ? "stock" : "stage " + CarSpec.engine(spec)});
        rows.add(new String[]{"Tyres", CarSpec.tyres(spec) == 0 ? "stock" : "stage " + CarSpec.tyres(spec)});
        rows.add(new String[]{"Suspension", new String[]{"stock", "sport", "lifted"}[CarSpec.suspension(spec)]});
        rows.add(new String[]{"Wheels", CarSpec.wheel(spec) < 0 ? "factory" : CarSpec.WHEEL_NAMES[Math.min(CarSpec.WHEEL_NAMES.length - 1, CarSpec.wheel(spec))]});
        rows.add(new String[]{"Condition", Math.round(car.getCondition()) + "%"});
        int yy = y1 + 28;
        for (String[] r : rows) {
            ctx.drawText(textRenderer, r[0], lx, yy, DIM, false);
            ctx.drawText(textRenderer, r[1], x + W - 17 - textRenderer.getWidth(r[1]), yy, SEG, false);
            yy += 10;
        }
        if (!t.sail) {                                              // the tank, as a bar of LCD segments
            double full = car.getFuel() / Math.max(1, car.fuelCapacity());
            String amount = Fuel.format(car.getFuel()) + " / " + (int) car.fuelCapacity() + (t.electric ? "" : " L");
            ctx.drawText(textRenderer, t.electric ? "Charge" : "Fuel", lx, yy + 1, DIM, false);
            ctx.drawText(textRenderer, amount, x + W - 17 - textRenderer.getWidth(amount), yy + 1, SEG, false);
            int bx = lx + 42, bw = x + W - 23 - textRenderer.getWidth(amount) - bx, n = bw / 5;
            for (int i = 0; i < n; i++) {
                ctx.fill(bx + i * 5, yy, bx + i * 5 + 4, yy + 8, (i + 0.5) / n <= full ? SEG : 0xFF8CA07A);
            }
        }
        ctx.drawText(textRenderer, "Esc to close", x + W / 2 - textRenderer.getWidth("Esc to close") / 2, y + H - 15, 0xFF9AA0AA, false);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
