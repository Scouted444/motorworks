package com.sammy.minedevice.client.phone;

import com.motorworks.client.Showroom;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

/**
 * Motorworks for MineDevice phones (part of Motorworks, not MineDevice): a car dealership and a CD burner, installed
 * from the phone's CatStore. It sits in MineDevice's phone package because that's the only way to plug an app into
 * the phone's home screen; it only uses the phone's drawing and button helpers.
 */
public final class MotorworksPhoneApp implements PhoneExtraApps.View {
    private static int page;      // 0 dealer, 1 CD burner
    private static int scroll;

    private MotorworksPhoneApp() {
    }

    /** Puts the app on the phone (called once on the client when MineDevice is loaded). */
    public static void install() {
        int a = 0xFF4FA3FF, b = 0xFF2E7DFF, c = 0xFF1B4FC4;
        PhoneAppIcons.Glyph glyph = PhoneAppIcons.glyph("wd", new int[]{0xFFFFFFFF, 0xFF1B2A40},
                "..............",
                "....wwwwww....",
                "...wddwwddw...",
                "..wddwwwwddw..",
                ".wwwwwwwwwwww.",
                "wwwwwwwwwwwwww",
                "wwddwwwwwwddww",
                "wwddwwwwwwddww",
                "wwwwwwwwwwwwww",
                ".dddd....dddd.",
                ".dddd....dddd.",
                "..............");
        int[] bands = {PhoneCanvas.mix(a, -1, 0.4f), a, b, c, PhoneCanvas.mix(c, 0xFF000000, 0.25f)};
        PhoneExtraApps.register(new PhoneExtraApps.AppDef("motorworks", "catstore.minedevice.app.motorworks.name",
                new PhoneAppIcons.AppIcon(bands, glyph), new MotorworksPhoneApp()));
    }

    @Override
    public void onOpen(PhoneScreen screen) {
        scroll = 0;
    }

    @Override
    public int backgroundColor(PhoneScreen screen) {
        return PhoneCanvas.isDark() ? 0xFF0E1117 : 0xFFF2F2F7;
    }

    @Override
    public void render(PhoneScreen screen, PhoneCanvas cv) {
        boolean dark = PhoneCanvas.isDark();
        int text = dark ? 0xFFFFFFFF : 0xFF101418, dim = dark ? 0xFF9AA4B4 : 0xFF6B7280, card = dark ? 0xFF1C2230 : 0xFFFFFFFF;
        int w = cv.width(), h = cv.height();
        int pad = Math.max(6, w / 24);
        int line = cv.font() != null ? cv.font().fontHeight + 3 : 12;

        // header + tabs
        int y = pad + 14;
        cv.text("Motorworks", pad, y, text);
        y += line + 6;
        int tabW = (w - pad * 3) / 2;
        tab(cv, "mw_tab_dealer", "Dealer", pad, y, tabW, line + 6, page == 0, () -> page = 0, dark);
        tab(cv, "mw_tab_cd", "CD Burner", pad * 2 + tabW, y, tabW, line + 6, page == 1, () -> page = 1, dark);
        y += line + 6 + pad;

        if (page == 0) {
            dealer(cv, pad, y, w - pad * 2, text, dim, card, line);
        } else {
            burner(cv, pad, y, w - pad * 2, h - y - pad, text, dim, card, line);
        }
    }

    private static void dealer(PhoneCanvas cv, int x, int y, int w, int text, int dim, int card, int line) {
        // the car, big
        int pic = Math.min(w, 96);
        cv.roundRect(x, y, w, pic / 2 + 18, 10, card);
        DrawContext ctx = cv.graphics();
        if (ctx != null) {
            float s = pic / 32f;
            ctx.getMatrices().push();
            ctx.getMatrices().translate(x + w / 2f - 8 * s, y + 6, 0);
            ctx.getMatrices().scale(s, s, 1f);
            ctx.drawItem(Showroom.preview(), 0, 0);
            ctx.getMatrices().pop();
        }
        y += pic / 2 + 18 + 6;
        y = picker(cv, "mw_model", Showroom.modelName(), x, y, w, line, text, card, Showroom::nextModel);
        y = picker(cv, "mw_year", Showroom.yearName(), x, y, w, line, text, card, Showroom::nextYear);
        int cy = y;
        y = picker(cv, "mw_color", "   " + Showroom.colorName(), x, y, w, line, text, card, Showroom::nextColor);
        cv.fill(x + 26, cy + (line + 8 - 9) / 2, 9, 9, Showroom.colorArgb());
        cv.text("Top speed " + Showroom.topSpeed(), x, y + 2, dim);
        y += line + 2;
        cv.text(Showroom.priceText(), x, y + 2, Showroom.canAfford() ? 0xFF2DB55D : 0xFFE5484D);
        y += line + 6;
        boolean ok = Showroom.canAfford();
        int bh = line + 10;
        cv.roundRect(x, y, w, bh, bh / 2, ok ? 0xFF2E7DFF : 0xFF8A8F98);
        String label = ok ? "Order and deliver" : "Not enough emeralds";
        cv.text(label, x + (w - cv.textWidth(label)) / 2, y + (bh - 8) / 2, 0xFFFFFFFF);
        if (ok) {
            cv.button("mw_order", x, y, w, bh, Showroom::order);
        }
    }

    private static int picker(PhoneCanvas cv, String id, String label, int x, int y, int w, int line, int text, int card,
                              java.util.function.IntConsumer step) {
        int h = line + 8;
        cv.roundRect(x, y, w, h, 8, card);
        cv.text("<", x + 8, y + (h - 8) / 2, 0xFF2E7DFF);
        cv.text(">", x + w - 14, y + (h - 8) / 2, 0xFF2E7DFF);
        String s = label;
        while (s.length() > 3 && cv.textWidth(s) > w - 44) {
            s = s.substring(0, s.length() - 1);
        }
        cv.text(s, x + (w - cv.textWidth(s)) / 2, y + (h - 8) / 2, text);
        cv.button(id + "_prev", x, y, w / 3, h, () -> step.accept(-1));
        cv.button(id + "_next", x + w - w / 3, y, w / 3, h, () -> step.accept(1));
        return y + h + 5;
    }

    private static void burner(PhoneCanvas cv, int x, int y, int w, int h, int text, int dim, int card, int line) {
        int blanks = Showroom.blankCds();
        cv.text(blanks > 0 ? blanks + " Blank CDs - tap a song to burn" : "You need Blank CDs", x, y, blanks > 0 ? dim : 0xFFE5484D);
        y += line + 4;
        List<String> songs = Showroom.songs();
        if (songs.isEmpty()) {
            cv.text("Put .mp3 files in", x, y, dim);
            cv.text(".minecraft/motorworks_music", x, y + line, text);
            return;
        }
        int rowH = line + 10;
        int fit = Math.max(1, (h - line - 30) / (rowH + 4));
        scroll = Math.max(0, Math.min(scroll, songs.size() - fit));
        for (int i = scroll; i < Math.min(songs.size(), scroll + fit); i++) {
            String file = songs.get(i);
            cv.roundRect(x, y, w, rowH, 8, card);
            String t = Showroom.title(file);
            while (t.length() > 3 && cv.textWidth(t) > w - 16) {
                t = t.substring(0, t.length() - 1);
            }
            cv.text(t, x + 8, y + (rowH - 8) / 2, text);
            if (blanks > 0) {
                cv.button("mw_song_" + i, x, y, w, rowH, () -> Showroom.burn(file));
            }
            y += rowH + 4;
        }
        if (songs.size() > fit) {
            int bw = (w - 6) / 2;
            cv.roundRect(x, y, bw, line + 6, 8, card);
            cv.text("Up", x + (bw - cv.textWidth("Up")) / 2, y + 3, 0xFF2E7DFF);
            cv.button("mw_up", x, y, bw, line + 6, () -> scroll = Math.max(0, scroll - fit));
            cv.roundRect(x + bw + 6, y, bw, line + 6, 8, card);
            cv.text("Down", x + bw + 6 + (bw - cv.textWidth("Down")) / 2, y + 3, 0xFF2E7DFF);
            cv.button("mw_down", x + bw + 6, y, bw, line + 6, () -> scroll += fit);
        }
    }

    private static void tab(PhoneCanvas cv, String id, String label, int x, int y, int w, int h, boolean on, Runnable click, boolean dark) {
        cv.roundRect(x, y, w, h, h / 2, on ? 0xFF2E7DFF : (dark ? 0xFF1C2230 : 0xFFE4E7EC));
        cv.text(label, x + (w - cv.textWidth(label)) / 2, y + (h - 8) / 2, on ? 0xFFFFFFFF : (dark ? 0xFFB8C2D0 : 0xFF404650));
        cv.button(id, x, y, w, h, click);
    }
}
