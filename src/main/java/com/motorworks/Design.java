package com.motorworks;

import java.util.Random;

/**
 * The drawing-board description of one showroom car: its proportions, body style, face, tail, wheels, trim and
 * numbers. {@link CarLibrary} makes one for every model from three things: the kind of car it is, the year it was
 * built and the brand's own styling habits, plus small quirks of its own so no two come out alike.
 *
 * Lengths are pixels (1/16 block) in the car's model space: +z forward, +y up, origin on the ground at the middle.
 */
public final class Design {
    /** Decades, oldest first: 1930s .. 2020s, then concept cars. */
    public static final int E30 = 0, E40 = 1, E50 = 2, E60 = 3, E70 = 4, E80 = 5, E90 = 6, E00 = 7, E10 = 8, E20 = 9, FUTURE = 10;

    /** How the back of the car is built. */
    public enum Rear { NOTCH, FAST, HATCH, BED, OPEN, MID }

    // ------------------------------------------------------------------ identity
    public final String id, name, segment;
    public final CarType.Brand brand;
    public final int year, decade;

    // ------------------------------------------------------------------ proportions
    /** Half width of the body, sill height, belt line, roof top, underside of the roof. */
    public float hw, sill, belt, roof, glassTop;
    /** Base of the windscreen, top of the windscreen, back of the roof, base of the rear screen. */
    public float cowl, wsTop, roofRear, backBase;
    /** Axles, the two ends, wheel radius and width. */
    public float fA, rA, nose, tail, wr, ww;
    /** Bonnet height at the screen and at the nose, height of the flat front face, length and side taper of the nose. */
    public float hood0, hood1, faceTop, noseLen, noseIn;
    /** Boot lid height, height of the flat rear face, length and side taper of the tail. */
    public float deck, tailTop, tailLen, tailIn;
    /** Half width of the glass at the belt and at the roof; how far the roof edge is bevelled in. */
    public float gBelt, gTop, bevel;
    /** Seat rows (front first, pixels), the bulkhead behind the last one, B and C pillars. */
    public float[] rows;
    public float cabRear, bPil, cPil;
    /** Half the wheel arch opening, its top, its corner cut. */
    public float arch, archTop, archCut;
    public Rear rear = Rear.NOTCH;
    public int doors = 4;
    public boolean vintage, cabover, sliding;
    public float seatX = 0.41f;

    // ------------------------------------------------------------------ styling
    public int grille, lamp, tailLamp, bumper, wheel, spoiler, hoodStyle, stripe, sideTrim;
    public float fin, fenderRise, flare, cPillar = 2f;
    public boolean twoTone, woodSides, roofRack, spareOnBack, runningBoards, bullBar, rollBar, snorkel, lightPods, sunroof,
            chromeTrim, blackTrim, whitewalls, vinylRoof, louvres, sideVents, taxiSign, fenderSkirts, raisedRoof, ornament,
            sideExhaust, skidPlate, antenna, landauBar, visor, softTop;
    /** Roof material: 0 body colour, 1 black, 2 white, 3 glass. */
    public int roofMat;
    /** Seat colour: 0 tan leather, 1 dark cloth, 2 red, 3 green vinyl. */
    public int seatMat;
    public int color;

    // ------------------------------------------------------------------ numbers
    public double maxSpeed, accel, brake, fuelUse, tank;
    public float horn;
    public boolean electric;
    /** Blocks. */
    public double cushion, floor;
    public int cargo;

    Design(CarType.Brand brand, String name, String segment, int year) {
        this.brand = brand;
        this.name = name;
        this.segment = segment;
        this.year = year;
        this.decade = year >= 2031 ? FUTURE : Math.max(0, Math.min(E20, (year - 1930) / 10));
        this.id = (brand.name() + "_" + name + "_" + year).toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        shape(new Random(id.hashCode() * 31L + 7));
    }

    // ================================================================== proportions by decade
    //                                         30s   40s   50s   60s   70s   80s   90s   00s   10s   20s   concept
    private static final float[] ROOF =      {29.5f, 29f,  28f,  26.5f, 26f,  26f,  26f,  27f,  26.5f, 26.5f, 25.5f};
    private static final float[] BELT =      {18f,   17.5f, 16.5f, 15.5f, 15f, 15f, 15f, 15.5f, 16.2f, 16.8f, 16f};
    private static final float[] SILL =      {5f,    4.5f, 4f,   3.5f, 3.5f, 3.5f, 3f,   3f,   2.6f, 2.5f, 2f};
    private static final float[] WHEEL =     {6.4f,  6.2f, 6f,   5.8f, 5.7f, 5.6f, 5.8f, 6.1f, 6.5f, 6.8f, 7.1f};
    private static final float[] RAKE =      {2.5f,  4f,   5f,   7f,   8f,   9f,   10.5f, 11f, 12f,  12.5f, 16f};
    private static final float[] BACK =      {3f,    5f,   5f,   6f,   6.5f, 7f,   9.5f, 10f,  12f,  13f,  15f};
    private static final float[] NOSE_LEN =  {2f,    3f,   2.5f, 2f,   2f,   1.6f, 4.5f, 4.5f, 4f,   3.2f, 7f};
    private static final float[] NOSE_FALL = {0.5f,  1.5f, 0.8f, 0.4f, 0.4f, 0.5f, 3.6f, 2.6f, 2f,   1f,   4.5f};
    private static final float[] HOOD_FALL = {0f,    0.4f, 0.3f, 0.2f, 0.3f, 0.8f, 1.6f, 1.3f, 1f,   0.7f, 2.5f};
    private static final float[] DECK =      {0f,    0.2f, 0f,   0f,   0.4f, 0.9f, 1.2f, 1.3f, 1.6f, 1.4f, 1.8f};
    private static final float[] OVER_F =    {0f,    1f,   2.5f, 4.5f, 5f,   3f,   2f,   1.2f, 1f,   0.8f, 0f};
    private static final float[] OVER_R =    {0f,    3f,   6.5f, 8f,   7.5f, 4.5f, 4f,   2.5f, 2f,   1.5f, 0.5f};

    private static float r(Random q, float spread) {
        return Math.round((q.nextFloat() * 2 - 1) * spread * 4) / 4f;
    }

    private void shape(Random q) {
        int e = decade;
        boolean suv = is("suv"), off = is("offroad"), pick = is("pickup"), van = is("van"), mpv = is("mpv"), micro = is("micro"),
                small = is("small"), sup = is("super"), roadster = is("roadster"), sport = is("sport"), muscle = is("muscle"),
                coupe = is("coupe"), wagon = is("wagon"), lux = is("lux"), exec = is("exec"), limo = is("limo"), taxi = is("taxi"),
                rod = is("hotrod"), compact = is("compact");
        boolean tall = suv || off || pick || van || mpv;

        // ---- base figures for the decade
        hw = e <= E50 ? 15f : e <= E70 ? 15.5f : e <= E00 ? 15f : 15.5f;
        roof = ROOF[e];
        belt = BELT[e];
        sill = SILL[e];
        wr = WHEEL[e];
        ww = e >= E10 ? 5.5f : e <= E60 ? 4.5f : 5f;
        float rakeF = RAKE[e], rakeR = BACK[e], overF = OVER_F[e], overR = OVER_R[e], ahead = e >= E30 && e <= E70 ? 1.5f : 0f;
        noseLen = NOSE_LEN[e];
        float noseFall = NOSE_FALL[e], hoodFall = HOOD_FALL[e], hoodLift = 0f, deckUp = DECK[e];
        noseIn = e >= E90 ? 1.6f : e >= E60 ? 0.6f : 1.2f;
        tailIn = e >= E90 ? 1.2f : 0.6f;
        tailLen = e >= E90 ? 3.5f : 2f;
        int nRows = 2;
        float legroom = 0f;
        float topIn = e <= E50 ? 2f : e <= E80 ? 1.5f : 1.8f;

        // ---- the kind of car
        if (micro) {
            hw -= 1.5f; overF = Math.min(overF, 0.5f); overR = 0f; roof += 1f; rakeF = Math.min(rakeF, 8f); noseLen = Math.min(noseLen, 3f);
            rear = e >= E70 || q.nextInt(3) == 0 ? Rear.HATCH : Rear.FAST; doors = 2; wr -= 0.5f; seatX = 0.37f; ahead = 0; rakeR = Math.min(rakeR, 6f);
        } else if (small) {
            overF *= 0.6f; overR = 0.5f; rear = e >= E70 ? Rear.HATCH : Rear.NOTCH; doors = q.nextInt(2) == 0 || e < E70 ? 2 : 4; ahead = 0;
            roof += e >= E90 ? 0.5f : 0f; rakeR = rear == Rear.HATCH ? 3f + q.nextInt(3) : 5f;
        } else if (compact) {
            overF *= 0.8f; overR *= 0.8f; ahead = 0;
        } else if (exec) {
            overF += 0.5f; overR += 1f; ahead += 2.5f; legroom = 1f;
        } else if (lux) {
            overF += 1f; overR += 2f; ahead += 4f; legroom = 2.5f; roof += 0.5f; hoodLift = 0.6f;
        } else if (limo) {
            overF += 1f; overR += 1.5f; ahead += 3f; nRows = 3; legroom = 1.5f; roof += 0.5f; hoodLift = 0.5f;
        } else if (taxi) {
            roof += 1.5f; legroom = 1.5f; ahead += 1f; taxiSign = true; rakeF -= 2f;
        } else if (coupe) {
            doors = 2; rear = q.nextInt(3) == 0 ? Rear.FAST : Rear.NOTCH; roof -= 0.75f; ahead += 2.5f; rakeR += 2f;
        } else if (muscle) {
            doors = 2; rear = e >= E60 && e <= E70 && q.nextInt(2) == 0 || q.nextInt(3) == 0 ? Rear.FAST : Rear.NOTCH; roof -= 0.75f; ahead += 5f;
            hoodLift = 0.8f; hw += 0.5f; rakeR += 1.5f; belt += e >= E10 ? 0.3f : 0f; ww += 1f; overF -= 0.5f;
        } else if (sport) {
            doors = 2; rear = Rear.FAST; roof -= 1.8f; belt -= 0.8f; ahead += 4f; overF *= 0.5f; overR *= 0.4f; sill -= 0.5f; ww += 0.75f; nRows = 1; rakeF += 1f; noseFall += 0.8f;
        } else if (roadster) {
            doors = 2; rear = Rear.OPEN; roof -= 3f; belt -= 1.2f; ahead += 3f; overF *= 0.5f; overR *= 0.5f; sill -= 0.5f; nRows = 1; noseFall += 0.6f;
        } else if (sup) {
            doors = 2; rear = Rear.MID; roof -= 2.6f; belt = Math.max(13.5f, belt - 2.2f); ahead = 0; overF = 0.5f; overR = 0f; sill = Math.max(1.8f, sill - 1.5f);
            nRows = 1; rakeF += 2.5f; noseLen = 6f; noseFall = 5.5f; hoodFall = 2.2f; hw += 0.5f; ww += 1.25f; noseIn = 1.5f; deckUp = 1f;
        } else if (rod) {
            doors = 2; nRows = 1; ahead = 3f; roof -= 2f;
        } else if (wagon) {
            rear = Rear.HATCH; overR = Math.max(3f, overR * 0.7f); rakeR = 3f + (e >= E90 ? 2.5f : 0f);
        } else if (mpv) {
            hw += 0.5f; roof += 3.2f; belt += 1.6f; rear = Rear.HATCH; nRows = 3; rakeF += 1.5f; ahead = 0; overF *= 0.6f; overR = 1f; rakeR = 3f; sliding = true; wr += 0.2f;
            hoodLift = -0.4f;
        } else if (van) {
            hw += 1f; roof += 5.5f; belt += 3.5f; rear = Rear.HATCH; nRows = 1; ahead = 0; overF *= 0.4f; overR = 2f; rakeR = 1f; sliding = true; wr += 0.6f; rakeF = Math.min(rakeF, 9f);
        } else if (suv) {
            hw += 0.75f; roof += 3.4f; belt += 3.2f; sill += 2.6f; wr += 1.1f; ww += 0.5f; rear = Rear.HATCH; overF *= 0.5f; overR = Math.min(2.5f, overR); rakeF = Math.min(rakeF, 10f);
            noseFall = Math.min(noseFall, 1.6f); noseLen = Math.min(noseLen, 3f); rakeR = e >= E00 ? 4f : 1.5f; hoodLift = e >= E90 ? -0.4f : -0.8f; ahead *= 0.5f;
        } else if (off) {
            hw += 0.3f; roof += 4f; belt += 4f; sill += 3.6f; wr += 1.6f; ww += 1f; rear = Rear.HATCH; overF = 0f; overR = 0f; rakeF = 3f + q.nextInt(3); noseFall = 0.3f; noseLen = 1.5f; noseIn = 0.4f;
            rakeR = 0.8f; hoodFall = 0.2f; doors = q.nextInt(3) == 0 && e >= E70 ? 4 : 2; hoodLift = -0.6f; ahead = 0;
        } else if (pick) {
            hw += 0.75f; roof += 3.6f; belt += 3.6f; sill += 2.8f; wr += 1.2f; ww += 0.5f; rear = Rear.BED; rakeF = Math.min(rakeF, 8.5f); noseFall = Math.min(noseFall, 1f); noseLen = 2.2f;
            overF = Math.min(overF, 2f); doors = e >= E90 && q.nextInt(5) < 3 ? 4 : 2; nRows = doors == 4 ? 2 : 1; hoodLift = e >= E00 ? 0f : -0.8f; ahead *= 0.5f; cargo = 27;
        }
        cabover = van && (brand.cabover || e <= E70 && q.nextInt(2) == 0) || micro && e <= E50 && q.nextInt(4) == 0;
        vintage = e <= E30 && !tall || rod || e == E40 && (lux || limo || exec || taxi) && q.nextInt(2) == 0;

        // ---- the brand's habits, then this model's own quirks
        roof += brand.roof;
        belt += brand.belt;
        overF += brand.length * 0.5f;
        overR += brand.length * 0.5f;
        noseFall = Math.max(0.2f, noseFall + brand.slope);
        noseLen = Math.max(1.4f, noseLen + brand.slope * 0.8f);
        rakeF = Math.max(2f, rakeF + brand.slope * 0.6f);
        roof += r(q, 0.6f);
        belt += r(q, 0.35f);
        overF = Math.max(0f, overF + r(q, 1.2f));
        overR = Math.max(0f, overR + r(q, 1.6f));
        ahead = Math.max(0f, ahead + r(q, 1f));
        rakeF = Math.max(2f, rakeF + r(q, 1f));
        rakeR = Math.max(0.8f, rakeR + r(q, 1f));
        noseFall = Math.max(0.2f, noseFall + r(q, 0.5f));
        hoodFall = Math.max(0f, hoodFall + r(q, 0.3f));
        wr += r(q, 0.15f);
        if (van && q.nextInt(3) == 0) {
            raisedRoof = true;
        }

        // ---- wheel arches first: everything sits over them
        arch = wr + (tall && !mpv ? 1.8f : 1.3f);
        archTop = wr * 2f + (tall && !mpv ? 1f : 0.6f);
        archCut = q.nextInt(4) == 0 && e >= E70 ? 1.2f : off ? 1.5f + q.nextInt(2) : 2.5f;
        belt = Math.max(belt, archTop + 2f);
        roof = Math.max(roof, belt + (rear == Rear.OPEN ? 6f : sup || sport ? 8f : 9f));
        roof = Math.max(roof, rear == Rear.OPEN ? 20f : 23.5f);
        glassTop = roof - (e >= E90 ? 1.5f : 2f);
        gBelt = hw - 2.4f;
        gTop = hw - 2.4f - topIn;
        bevel = e >= E90 ? 1.3f : 1f;

        // ---- lay out the cabin from the windscreen back (cowl = 0 for now)
        cowl = 0f;
        wsTop = -rakeF;
        float row = Math.min(-14.8f, wsTop - 5.4f);
        if (cabover) {
            wsTop = -Math.min(rakeF, 3f);
            row = -13.5f;
        }
        if (vintage) {
            hw = 12.5f;
            seatX = 0.33f;
            gBelt = 11.2f;
            gTop = 10.6f;
            belt = Math.max(belt, 17f);
            roof -= sport ? 1.5f : 0f;
            wr = rod ? 6f : 6.3f;
            ww = rod ? 6f : 4f;
        }
        rows = new float[nRows];
        for (int i = 0; i < nRows; i++) {
            rows[i] = row - i * (limo && i == 1 ? 10.5f : 8.8f) - (i > 0 ? legroom : 0f);
        }
        float last = rows[nRows - 1];
        boolean two2 = nRows == 2 && doors == 2 && (coupe || muscle);
        cabRear = last - 4.4f;
        if (cabover) {
            fA = -6f - q.nextInt(3);
            nose = 3.2f;
            noseLen = 2.2f;
            noseFall = 1f;
        } else {
            fA = arch + ahead;
            nose = fA + arch + noseLen + overF;
        }
        if (vintage) {
            fA = 14f + ahead + q.nextInt(3);
            nose = fA + (rod ? 3.5f : 2.5f);
        }
        switch (rear) {
            case NOTCH -> {
                rA = cabRear - arch;
                roofRear = last - (two2 ? 1.5f : 3.4f);
                backBase = roofRear - rakeR;
                tail = Math.min(rA - arch - tailLen - overR, backBase - tailLen - 4f);
            }
            case FAST -> {
                rA = cabRear - arch - (nRows == 1 ? 1.5f : 0f);
                roofRear = last - (micro ? 3f : nRows == 1 ? 3.5f : two2 ? 0.5f : 2.5f);
                tail = rA - arch - tailLen - overR;
                backBase = tail + tailLen + (micro ? 1f : 2.5f + q.nextInt(3));
            }
            case HATCH -> {
                float over = micro || small ? 5.4f : off && doors == 2 ? 6f : 0f;
                rA = over > 0 ? last - over : van ? row - 22f - q.nextInt(6) : cabRear - arch + (suv ? 4f : mpv ? 5f : 0f);
                tail = rA - arch - tailLen - overR;
                if (van) {
                    tail = Math.min(tail, row - 36f);
                }
                roofRear = tail + tailLen * 0.5f + rakeR;
                backBase = tail + tailLen * 0.5f;
            }
            case BED -> {
                cabRear = last - 5.2f;
                float bed = doors == 4 ? 21f : 27f;
                bed += r(q, 2f);
                tail = cabRear - bed;
                rA = Math.min(cabRear - arch - 1.5f, tail + bed * 0.44f);
                tail = Math.min(tail, rA - arch - 3.5f);
                roofRear = cabRear + 0.2f;
                backBase = cabRear;
            }
            case OPEN -> {
                rA = cabRear - arch - 1f;
                tail = rA - arch - tailLen - overR;
                roofRear = last - 4f;
                backBase = cabRear;
            }
            case MID -> {
                rA = cabRear - arch - 4.5f;
                roofRear = last - 3f;
                tail = rA - arch - tailLen - overR;
                backBase = tail + tailLen + 3f + q.nextInt(4);
            }
        }
        if (vintage) {
            roofRear = last - 4f;
            backBase = cabRear - (rod ? 1f : 4f);
            rA = cabRear - (rod ? 5f : 3.5f);
            tail = rA - (rod ? 6f : 8.5f);
        }
        // ---- heights along the car
        hood0 = belt + hoodLift * 0.5f;
        hood0 = Math.max(hood0, archTop + 1f);
        hood1 = Math.max(archTop + 0.5f, belt + hoodLift - hoodFall);
        faceTop = Math.max(sill + (sup || sport ? 5f : 7f), hood1 - noseFall);
        deck = Math.max(archTop + 0.8f, belt + deckUp);
        if (rear == Rear.HATCH || rear == Rear.BED) {
            deck = belt;
        }
        tailTop = deck - (e >= E90 ? 1f : 0.4f);
        bPil = doors == 4 ? rows[0] - 1.4f : Math.max(rows[0] - 6.2f, rA + arch + 0.4f);
        cPil = rA + arch + 1f;
        if (nRows == 3 && !limo) {
            cPil = Math.min(cPil, rows[1] - 3f);
        }

        // ---- centre the car on its entity
        float s = -(nose + tail) / 2f;
        cowl += s; wsTop += s; roofRear += s; backBase += s; fA += s; rA += s; nose += s; tail += s; cabRear += s; bPil += s; cPil += s;
        for (int i = 0; i < nRows; i++) {
            rows[i] += s;
        }
        // Seats: heads just clear the roof; open cars sit by the belt line instead.
        double head = roof / 16.0 - (e >= E90 ? 0.02 : 0.03) - 1.335;
        cushion = rear == Rear.OPEN ? Math.max(belt / 16.0 - 0.60, sill / 16.0 + 0.05) : Math.max(head, sill / 16.0 + 0.005);
        if (cabover) {
            cushion = Math.max(cushion, archTop / 16.0 + 0.03);
        }
        if (rear != Rear.OPEN && cushion > head) {                          // the seat can't go any lower, so the roof goes up
            float up = (float) ((cushion - head) * 16.0);
            roof += up;
            glassTop += up;
        }
        floor = Math.max(sill / 16.0 - 0.005, cushion - (tall ? 0.06 : 0.01));
        style(q);
        numbers(q);
    }

    private boolean is(String s) {
        return segment.equals(s);
    }

    /** Is it this kind of car ("suv", "van", ...)? */
    public boolean is2(String s) {
        return segment.equals(s);
    }

    /** Front face, tail, wheels and trim: what the brand was doing that decade, adjusted for the kind of car. */
    private void style(Random q) {
        int e = decade;
        boolean suv = is("suv"), off = is("offroad"), pick = is("pickup"), van = is("van"), sup = is("super"), sport = is("sport") || is("roadster"),
                muscle = is("muscle"), lux = is("lux") || is("limo"), micro = is("micro"), rod = is("hotrod");
        grille = brand.grille(e, q);
        lamp = brand.lamp(e, q);
        tailLamp = brand.tail(e, q);
        wheel = brand.wheel(e, q);
        bumper = e <= E40 ? 1 : e <= E60 ? (q.nextInt(2) == 0 ? 2 : 1) : e == E70 ? (q.nextInt(3) == 0 ? 3 : 2) : e == E80 ? 3 : e <= E00 ? 4 : e == FUTURE ? 0 : 6;
        chromeTrim = e <= E70 || lux && e <= E10 || e == E80 && q.nextInt(3) == 0;
        blackTrim = e == E80 || e >= E20 || off || (suv || pick) && e >= E80 && q.nextInt(2) == 0;
        whitewalls = e <= E60 && !sport && !sup && !off && !van && q.nextInt(5) < 3 || e == E70 && lux;
        seatMat = lux || is("exec") ? q.nextInt(3) == 0 ? 2 : 0 : sport || sup || muscle ? (q.nextInt(3) == 0 ? 2 : 1) : e <= E60 ? new int[]{0, 2, 3, 1}[q.nextInt(4)] : q.nextInt(3) == 0 ? 0 : 1;
        antenna = e >= E90 && e <= E20;
        fenderRise = e == E50 ? 1f : e == E40 ? 1.2f : e == E60 && q.nextInt(2) == 0 ? 0.5f : 0f;
        // tail fins peaked at the end of the fifties
        if ((year >= 1955 && year <= 1964) && !sport && !van && !pick && !off && !micro && !is("taxi") && rear != Rear.HATCH) {
            fin = brand.fins ? (year >= 1957 && year <= 1960 ? 4.5f : 2.4f) : q.nextInt(3) == 0 ? 1.4f : 0f;
            if (fin > 2f) {
                tailLamp = 9;
            }
        }
        if (fin <= 2f && tailLamp == 9) {
            tailLamp = e >= E60 ? 7 : 1;
        }
        twoTone = (e == E50 && !sup && !off && q.nextInt(5) < 3) || (e == E30 && !rod && q.nextInt(2) == 0) || ((e == E80 || e == E70) && (pick || van) && q.nextInt(2) == 0)
                || e == E20 && lux;
        if (is("wagon") && (e <= E80) && (brand == CarType.Brand.TAMARACK || q.nextInt(3) == 0)) {
            woodSides = true;
            twoTone = false;
        }
        vinylRoof = e == E70 && (lux || is("exec") || muscle || is("coupe")) && q.nextInt(5) < 3;
        landauBar = vinylRoof && lux;
        roofMat = e == E20 && q.nextInt(2) == 0 ? 1 : e == FUTURE ? 3 : e == E10 && q.nextInt(4) == 0 ? 1 : 0;
        if (micro && e >= E10 || e == E50 && twoTone) {
            roofMat = 2;
        }
        sunroof = roofMat == 0 && e >= E80 && !vinylRoof && rear != Rear.OPEN && !sup && q.nextInt(3) == 0 && e != E00;      // (none in the 2000s)
        roofRack = (is("wagon") || suv || off) && q.nextInt(2) == 0;
        if (suv || off) {
            spareOnBack = off ? q.nextInt(4) != 0 : e <= E00 && q.nextInt(3) == 0;
            runningBoards = e >= E80 && q.nextInt(2) == 0;
            skidPlate = true;
        }
        if (off) {
            bullBar = q.nextInt(2) == 0;
            snorkel = q.nextInt(4) == 0 && e >= E60;
            lightPods = q.nextInt(3) == 0 && e >= E70;
            lamp = e >= E10 ? (q.nextInt(2) == 0 ? 0 : 6) : 0;
            wheel = e >= E80 ? 9 : 0;
            bumper = 5;
            flare = 1.2f;
            grille = brand.truckGrille;
        } else if (suv || pick) {
            flare = e >= E80 && q.nextInt(2) == 0 ? 0.8f : 0f;
            bumper = e <= E60 ? 1 : e <= E00 ? 5 : pick ? 5 : 6;
            if (pick) {
                rollBar = e >= E80 && e <= E00 && q.nextInt(3) == 0;
                grille = brand.truckGrille;
                visor = e <= E70 && q.nextInt(3) == 0;
                if (wheel == 8 || wheel == 2) {
                    wheel = 9;
                }
            }
        }
        if (muscle) {
            hoodStyle = new int[]{1, 3, 1, 5}[q.nextInt(4)];
            stripe = new int[]{1, 2, 0, 3, 4}[q.nextInt(5)];
            spoiler = e >= E60 ? new int[]{0, 1, 2, 3}[q.nextInt(4)] : 0;
            sideVents = q.nextInt(2) == 0;
            louvres = rear == Rear.FAST && e == E70;
        } else if (sup) {
            spoiler = e >= E80 ? new int[]{4, 1, 4, 5}[q.nextInt(4)] : 1;
            sideVents = true;
            hoodStyle = e >= E90 ? 4 : 0;
            stripe = q.nextInt(6) == 0 ? 1 : 0;
            bumper = 0;
            if (e == E70 || e == E80 || e == E60 && q.nextInt(3) == 0) {
                lamp = 8;
            }
            flare = e >= E80 && q.nextInt(2) == 0 ? 0.8f : 0f;
        } else if (sport) {
            spoiler = e >= E80 && rear != Rear.OPEN ? new int[]{0, 1, 3, 4}[q.nextInt(4)] : e >= E60 && q.nextInt(3) == 0 ? 2 : 0;
            hoodStyle = new int[]{0, 0, 3, 4}[q.nextInt(4)];
            stripe = q.nextInt(5) == 0 ? 1 + q.nextInt(4) : 0;
            bumper = e <= E60 ? 1 : e == E70 || e == E80 ? 3 : e <= E00 ? 4 : 6;
            if (e == E80 && q.nextInt(2) == 0 || e == E90 && q.nextInt(4) == 0) {
                lamp = 8;
            }
            sideVents = q.nextInt(3) == 0;
            softTop = rear == Rear.OPEN;
        } else {
            hoodStyle = lux && e <= E70 ? 2 : (pick || suv) && e >= E60 && q.nextInt(2) == 0 ? 3 : 0;
            if (is("small") || is("coupe")) {
                spoiler = rear == Rear.HATCH && e >= E80 ? 5 : e >= E80 && q.nextInt(3) == 0 ? 1 + q.nextInt(3) : 0;
                stripe = e >= E70 && q.nextInt(6) == 0 ? 3 : 0;
            } else if (suv && e >= E00) {
                spoiler = 5;
            }
        }
        if (stripe == 1 && hoodStyle == 1) {
            hoodStyle = 3;
        }
        ornament = lux && e <= E90;
        fenderSkirts = lux && (e == E50 || e == E40) && !vintage;
        sideExhaust = (muscle || rod) && q.nextInt(4) == 0;
        cPillar = rear == Rear.FAST && doors == 2 ? 4f + q.nextInt(3) : lux || vinylRoof ? 5f : e == E70 || e == E60 ? 2.5f + q.nextInt(3) : e >= E10 ? 3.5f : 2f + q.nextInt(2);
        sideTrim = e <= E50 ? 1 + q.nextInt(2) : e == E60 || e == E70 ? 1 + q.nextInt(4) : e == E80 ? (q.nextInt(4) == 0 ? 4 : 3) : e == E90 ? 3 + q.nextInt(2) * 2 : e >= E10 ? 5 + q.nextInt(3) : 5 * q.nextInt(2);
        if (sup || rod || woodSides || stripe == 2 || stripe == 3) {
            sideTrim = 0;
        }
        int[] pick0 = brand.colors;
        color = pick0[q.nextInt(pick0.length)];
        if (e <= E40 && q.nextInt(2) == 0) {
            color = new int[]{15, 25, 27, 31, 33}[q.nextInt(5)];           // sober pre-war shades
        } else if (e == E50 && q.nextInt(2) == 0) {
            color = new int[]{16, 17, 18, 19, 20}[q.nextInt(5)];           // fifties pastels
        } else if (e == E70 && q.nextInt(2) == 0) {
            color = new int[]{21, 22, 23, 24, 12}[q.nextInt(5)];           // seventies earth tones
        }
        if (taxiSign) {
            color = brand == CarType.Brand.EASTWICK ? 15 : 4;
        }
        electric = brand.electric || e == FUTURE;
        if (electric && e >= E10) {
            hoodStyle = 0;
            chromeTrim = false;
        }
    }

    private void numbers(Random q) {
        double top, acc, br, use, cap;
        switch (segment) {
            case "micro" -> { top = 0.82; acc = 0.036; br = 0.060; use = 0.55; cap = 30; }
            case "small" -> { top = 0.98; acc = 0.042; br = 0.066; use = 0.72; cap = 40; }
            case "compact" -> { top = 1.05; acc = 0.041; br = 0.065; use = 0.9; cap = 48; }
            case "exec" -> { top = 1.22; acc = 0.045; br = 0.070; use = 1.15; cap = 62; }
            case "lux" -> { top = 1.18; acc = 0.041; br = 0.066; use = 1.35; cap = 75; }
            case "limo" -> { top = 1.06; acc = 0.034; br = 0.060; use = 1.5; cap = 85; }
            case "taxi" -> { top = 1.00; acc = 0.038; br = 0.064; use = 1.0; cap = 60; }
            case "coupe" -> { top = 1.28; acc = 0.050; br = 0.074; use = 1.1; cap = 55; }
            case "muscle" -> { top = 1.48; acc = 0.066; br = 0.070; use = 1.6; cap = 65; }
            case "sport" -> { top = 1.50; acc = 0.062; br = 0.086; use = 1.2; cap = 55; }
            case "roadster" -> { top = 1.32; acc = 0.056; br = 0.082; use = 0.95; cap = 48; }
            case "super" -> { top = 1.85; acc = 0.076; br = 0.095; use = 1.7; cap = 75; }
            case "hotrod" -> { top = 1.42; acc = 0.072; br = 0.060; use = 1.6; cap = 45; }
            case "wagon" -> { top = 1.06; acc = 0.040; br = 0.064; use = 1.05; cap = 60; }
            case "mpv" -> { top = 0.98; acc = 0.036; br = 0.058; use = 1.2; cap = 68; }
            case "van" -> { top = 0.88; acc = 0.031; br = 0.054; use = 1.4; cap = 75; }
            case "suv" -> { top = 1.04; acc = 0.038; br = 0.060; use = 1.35; cap = 74; }
            case "offroad" -> { top = 0.92; acc = 0.040; br = 0.060; use = 1.4; cap = 70; }
            case "pickup" -> { top = 0.96; acc = 0.034; br = 0.056; use = 1.45; cap = 85; }
            default -> { top = 1.12; acc = 0.042; br = 0.067; use = 1.0; cap = 55; }
        }
        // engineering moves on, slowly
        double[] pace = {0.62, 0.68, 0.76, 0.86, 0.84, 0.90, 0.98, 1.04, 1.08, 1.10, 1.18};
        double[] stop = {0.60, 0.66, 0.74, 0.80, 0.84, 0.92, 1.00, 1.06, 1.12, 1.16, 1.30};
        maxSpeed = top * pace[decade] * brand.power * (0.96 + q.nextInt(9) * 0.01);
        accel = acc * (0.4 + 0.6 * pace[decade]) * brand.power * (electric ? 1.25 : 1.0);
        brake = br * stop[decade];
        fuelUse = use * (decade <= E70 ? 1.2 : decade >= E10 ? 0.85 : 1.0) * (electric ? 0.6 : 1.0);
        tank = cap;
        horn = (float) (is("micro") || is("small") ? 1.25 : is("lux") || is("limo") ? 0.72 : is("pickup") || is("van") || is("suv") ? 0.78 : 0.95) + (q.nextInt(5) - 2) * 0.03f;
        if (is("wagon") || is("van") || is("mpv") || is("suv")) {
            cargo = is("van") ? 54 : 27;
        } else if (rear == Rear.HATCH) {
            cargo = 27;
        } else if (rear != Rear.BED) {
            cargo = is("super") || rear == Rear.OPEN || vintage ? 0 : 27;
        }
    }

    // ================================================================== what the game needs to know

    public double[][] seats() {
        double y = cushion - 0.58;
        double[][] s = new double[rows.length * 2][];
        for (int i = 0; i < rows.length; i++) {
            double x = i == 0 ? seatX : Math.min(seatX, doors == 2 && !is("van") ? 0.36 : seatX);
            s[i * 2] = new double[]{-x, rows[i] / 16.0, y};
            s[i * 2 + 1] = new double[]{x, rows[i] / 16.0, y};
        }
        return s;
    }

    /** Width of the inside, door card to door card (half, blocks). */
    public float inner() {
        return (hw - 3f) / 16f;
    }

    public CarType.Door[] doorList() {
        float xin = inner() - 0.103f;
        boolean win = rear != Rear.OPEN && !is("hotrod");
        float archRear = fA - arch;
        float bottom = cabover ? archTop + 0.4f : sill + 1.2f;
        float front = cabover ? cowl - 0.4f : Math.min(cowl, archRear);
        float seam = doors == 4 || sliding ? bPil - 1f : Math.max(rA + arch + 0.3f, bPil - 0.5f);
        CarType.Door a = new CarType.Door(seam, front, bottom, belt, hw, xin, false, win, glassTop, bPil - 0.05f, cowl + 0.05f,
                bPil, cowl, bPil, wsTop, gBelt, gTop);
        if (doors != 4 && !sliding) {
            return new CarType.Door[]{a};
        }
        float back = Math.max(rA + arch + 0.2f, rear == Rear.HATCH && is("van") ? seam - 14f : -99f);
        boolean win2 = win && !is("van");
        float cb = rearGlassBottom(), ct = rearGlassTop();
        float lo = cabover ? archTop + 0.4f : sill + 1.2f;
        CarType.Door c = new CarType.Door(Math.min(back, seam - 5f), seam, lo, belt, hw, xin, sliding, win2, glassTop, Math.min(cb, ct) - 0.05f, bPil - 1.95f,
                cb, bPil - 2f, ct, bPil - 2f, gBelt, gTop);
        return new CarType.Door[]{a, c};
    }

    /** Back edge of the rear side window, at the belt and at the roof. */
    public float rearGlassBottom() {
        return switch (rear) {
            case NOTCH -> backBase + cPillar * 0.6f;
            case FAST -> Math.max(backBase + 6f, cabRear - 4f);
            case BED -> cabRear + 2f;
            default -> cPil;
        };
    }

    public float rearGlassTop() {
        return switch (rear) {
            case NOTCH -> roofRear + cPillar * 0.6f;
            case FAST -> roofRear + 1f;
            case BED -> cabRear + 2f;
            default -> cPil;
        };
    }

    public float[] fuelCapAt() {
        float z = is("van") || rear == Rear.HATCH && !is("wagon") && !is("mpv") ? rA + arch + 1.6f : rA + arch + 1.6f;
        float y = Math.min(belt - 2.6f, archTop - 0.2f);
        if (rear == Rear.MID) {
            z = rA + arch + 2f;
        }
        return new float[]{-(vintage ? 12.5f : hw) / 16f, Math.max(sill + 3f, y) / 16f, z / 16f};
    }

    public float width() {
        return Math.round(((vintage ? 15.5f : hw) * 2 + 1) / 16f * 20) / 20f;
    }

    /** Collision height: the tallest thing that matters. */
    public float height() {
        return Math.round(Math.max(1.35f, roof / 16f + (raisedRoof ? 0.35f : 0f)) * 20) / 20f;
    }

    public float wheelbase() {
        return (fA - rA) / 16f;
    }

    /** What its load space is called. */
    public String cargoName() {
        return rear == Rear.BED ? "Truck Bed" : is2("van") ? "Cargo" : rear == Rear.MID ? "Front Trunk" : "Trunk";
    }

    /** Showroom price in emeralds: by the kind of car, then by how collectable (or how new) it is. */
    public int price() {
        double base = switch (segment) {
            case "micro" -> 6;
            case "small" -> 8;
            case "compact" -> 10;
            case "taxi" -> 12;
            case "sedan" -> 13;
            case "wagon", "van" -> 14;
            case "mpv" -> 15;
            case "pickup" -> 16;
            case "coupe", "offroad" -> 18;
            case "suv" -> 19;
            case "exec" -> 22;
            case "muscle", "roadster" -> 24;
            case "hotrod" -> 26;
            case "sport" -> 32;
            case "lux" -> 38;
            case "limo" -> 46;
            default -> 60;                                          // supercars
        };
        double age = new double[]{1.3, 1.0, 1.1, 1.15, 0.85, 0.75, 0.8, 0.95, 1.1, 1.3, 1.8}[decade];
        return Math.max(4, (int) Math.round(base * age + maxSpeed * 3 + (electric ? 3 : 0)));
    }

    /** "1957 Halden Regent" */
    public String fullName() {
        return brand.display + " " + name;
    }

    /** What the showroom calls this kind of car. */
    public String segmentName() {
        return switch (segment) {
            case "micro" -> "City car";
            case "small" -> decade >= E70 ? "Hatchback" : "Small saloon";
            case "compact" -> "Compact sedan";
            case "exec" -> "Executive sedan";
            case "lux" -> "Luxury sedan";
            case "limo" -> "Limousine";
            case "taxi" -> "Taxi";
            case "coupe" -> "Coupe";
            case "muscle" -> "Muscle car";
            case "sport" -> "Sports car";
            case "roadster" -> "Roadster";
            case "super" -> "Supercar";
            case "hotrod" -> "Hot rod";
            case "wagon" -> "Wagon";
            case "mpv" -> "Minivan";
            case "van" -> "Van";
            case "suv" -> "SUV";
            case "offroad" -> "4x4";
            case "pickup" -> "Pickup";
            default -> "Sedan";
        };
    }
}
