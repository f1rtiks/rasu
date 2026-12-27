package ua.rasy.client.gfx;

/** Тло дерев, сцени барабана й великі деталі побудов. Згенеровано з макета; координати в сітці 400×225 (сцени 100×100). */
@SuppressWarnings({"UnnecessaryLocalVariable", "SameParameterValue"})
final class Scenes {
    interface K { int a(double q); }
    interface Paint { void a(Px g, double t, K k); }
    private interface CF { void a(int c, double... v); }
    private interface D1 { double a(double x); }

    private static void scenes0(Px g, double t, K k) {
        Art.disc(g, (int) (k.a(0.15)), 50.0, 46.0, 34.0);
        Art.disc(g, (int) (k.a(0.3)), 50.0, 46.0, 31.0);
        Art.r(g, (int) 0xFF0B070B, 0.0, 78.0, 100.0, 22.0);
        { double[] a0 = {8.0, 22.0, 72.0, 88.0}; for (int n1 = 0; n1 < a0.length; n1++) { double i = n1; double x = a0[n1]; Art.r(g, (int) 0xFF1C1219, x, (68.0 - ((i % 2.0) * 3.0)), 7.0, 14.0); Art.r(g, (int) 0xFF1C1219, (x + 1.0), (66.0 - ((i % 2.0) * 3.0)), 5.0, 2.0); } }
        Art.r(g, (int) 0xFF1C1219, 33.0, 74.0, 2.0, 9.0);
        Art.r(g, (int) 0xFF1C1219, 30.0, 76.0, 8.0, 2.0);
        for (double i = 0.0; (i < 4.0); i++) { double x = ((((t * 9.0) + (i * 31.0)) % 120.0) - 10.0); double y = ((18.0 + (i * 7.0)) + (Math.sin(((t * 3.0) + i)) * 3.0)); double f = (Math.floor(((t * 6.0) + i)) % 2.0); Art.r(g, (int) 0xFF0B070B, x, y, 2.0, 2.0); Art.r(g, (int) 0xFF0B070B, (x - 3.0), (y - f), 3.0, 1.0); Art.r(g, (int) 0xFF0B070B, (x + 2.0), (y - f), 3.0, 1.0); }
    }

    private static void scenes1(Px g, double t, K k) {
        Art.disc(g, (int) (k.a(0.35)), 50.0, 34.0, 24.0);
        { double[][] a1 = {{12.0, 40.0}, {28.0, 30.0}, {74.0, 32.0}, {90.0, 42.0}}; for (int n2 = 0; n2 < a1.length; n2++) { double i = n2; double x = a1[n2][0]; double y = a1[n2][1]; Art.r(g, (int) 0xFF3B2A1B, (x - 2.0), y, 5.0, 50.0); Art.disc(g, (int) (k.a((((i % 2.0) != 0) ? (-0.35) : (-0.5)))), x, y, 13.0); Art.disc(g, (int) (k.a((-0.2))), (x - 4.0), (y - 5.0), 6.0); } }
        Art.r(g, (int) (k.a((-0.45))), 0.0, 80.0, 100.0, 20.0);
        Art.r(g, (int) 0xFF2F7F8F, 30.0, 85.0, 42.0, 5.0);
        Art.r(g, (int) 0xFF7FD0D8, (36.0 + (Math.sin(t) * 4.0)), 87.0, 12.0, 1.0);
        for (double i = 0.0; (i < 9.0); i++) if ((Math.sin(((t * 2.0) + (i * 2.0))) > 0.0)) Art.r(g, (int) 0xFFF6FFA0, ((8.0 + (i * 10.0)) + (Math.sin((t + i)) * 4.0)), (62.0 + (Math.cos(((t * 0.8) + i)) * 12.0)), 2.0, 2.0);
    }

    private static void scenes2(Px g, double t, K k) {
        for (double i = 0.0; (i < 14.0); i++) Art.r(g, (int) (k.a(0.6)), (Art.rnd(i) * 100.0), (Art.rnd((i + 40.0)) * 40.0), 1.0, 1.0);
        Art.tri(g, (int) (k.a((-0.35))), 18.0, 42.0, 60.0, 1.0);
        Art.tri(g, (int) (k.a((-0.35))), 84.0, 38.0, 60.0, 1.0);
        Art.tri(g, (int) (k.a((-0.6))), 50.0, 56.0, 50.0, 1.3);
        Art.r(g, (int) (k.a(0.7)), 16.0, 44.0, 5.0, 3.0);
        Art.r(g, (int) (k.a(0.7)), 82.0, 40.0, 5.0, 3.0);
        if (((t % 3.0) < 0.18)) Art.bolt(g, (int) 0xFFFFFFFF, 20.0, 16.0);
        if ((((t + 1.4) % 3.0) < 0.15)) Art.bolt(g, (int) 0xFFEFE4FF, 82.0, 12.0);
        double f = (Math.floor((t * 8.0)) % 2.0);
        Art.r(g, (int) 0xFFFF9A3A, 47.0, (88.0 - f), 6.0, (6.0 + f));
        Art.r(g, (int) 0xFFFFE27A, 49.0, 90.0, 2.0, 4.0);
    }

    private static void scenes3(Px g, double t, K k) {
        Art.disc(g, (int) 0xFFE9EEF7, 50.0, 40.0, 30.0);
        Art.disc(g, (int) 0xFFCDD6E6, 38.0, 32.0, 5.0);
        Art.disc(g, (int) 0xFFCDD6E6, 62.0, 52.0, 6.0);
        Art.r(g, (int) 0xFF121722, 0.0, 82.0, 100.0, 18.0);
        { double[][] a2 = {{8.0, 40.0}, {20.0, 28.0}, {82.0, 30.0}, {93.0, 42.0}, {70.0, 18.0}, {31.0, 16.0}}; for (int n3 = 0; n3 < a2.length; n3++) { double x = a2[n3][0]; double s = a2[n3][1]; Art.pine(g, (int) 0xFF121722, x, 84.0, s); } }
    }

    private static void scenes4(Px g, double t, K k) {
        Art.disc(g, (int) 0xFFF3DC92, 76.0, 22.0, 9.0);
        Art.tri(g, (int) (k.a(0.1)), 24.0, 30.0, 70.0, 0.9);
        Art.tri(g, (int) (k.a(0.18)), 78.0, 38.0, 62.0, 1.0);
        Art.tri(g, (int) (k.a((-0.25))), 50.0, 52.0, 50.0, 1.6);
        { double[] a3 = {10.0, 22.0, 76.0, 90.0}; for (int n4 = 0; n4 < a3.length; n4++) { double i = n4; double x = a3[n4]; Art.pine(g, (int) (k.a((-0.6))), x, 88.0, (22.0 + ((i % 2.0) * 6.0))); } }
        Art.r(g, (int) (k.a((-0.6))), 0.0, 88.0, 100.0, 12.0);
        double s = (Math.abs(Math.sin((t * 3.0))) * 3.0);
        { double[] a4 = {30.0, 44.0, 60.0}; for (int n5 = 0; n5 < a4.length; n5++) { double i = n5; double x = a4[n5]; Art.r(g, (int) (k.a((-0.1))), x, (86.0 - (((i % 2.0) != 0) ? s : (3.0 - s))), 6.0, 4.0); } }
    }

    private static void scenes5(Px g, double t, K k) {
        for (double b = 0.0; (b < 3.0); b++) for (double x = 0.0; (x < 100.0); x += 2.0) Art.r(g, (int) (Art.pick(b, 0xFF6FE3C4, 0xFF8FD7FF, 0xFFB9A6FF)), x, ((14.0 + (b * 9.0)) + (Math.sin((((x * 0.07) + t) + b)) * 5.0)), 2.0, 4.0);
        Art.r(g, (int) 0xFFE8F6FF, 0.0, 80.0, 100.0, 20.0);
        { double[][] a5 = {{10.0, 38.0}, {22.0, 24.0}, {78.0, 28.0}, {91.0, 42.0}}; for (int n6 = 0; n6 < a5.length; n6++) { double x = a5[n6][0]; double h = a5[n6][1]; Art.tri(g, (int) 0xFF8FD0EE, x, (84.0 - h), h, 0.22); Art.r(g, (int) 0xFFE8F6FF, x, (86.0 - h), 1.0, (h - 6.0)); } }
    }

    private static void scenes6(Px g, double t, K k) {
        Art.r(g, (int) 0xFF2A0A1C, 0.0, 0.0, 100.0, 100.0);
        for (double i = 0.0; (i < 10.0); i++) Art.r(g, (int) 0xFF4A1230, (i * 10.0), 0.0, 10.0, (8.0 + (Art.rnd(i) * 14.0)));
        { double[] a6 = {6.0, 86.0}; for (int n7 = 0; n7 < a6.length; n7++) { double x = a6[n7]; Art.r(g, (int) 0xFFFF7A22, x, 0.0, 8.0, 84.0); Art.r(g, (int) 0xFFFFC04A, (x + 2.0), ((t * 22.0) % 84.0), 3.0, 10.0); } }
        Art.r(g, (int) 0xFF4A1230, 0.0, 80.0, 100.0, 20.0);
        Art.r(g, (int) 0xFF7A1D4C, 0.0, 80.0, 100.0, 2.0);
        { double[] a7 = {24.0, 72.0}; for (int n8 = 0; n8 < a7.length; n8++) { double i = n8; double x = a7[n8]; double f = (Math.floor(((t * 7.0) + i)) % 3.0); Art.r(g, (int) 0xFF37D5CF, x, (70.0 - f), 5.0, (10.0 + f)); Art.r(g, (int) 0xFFC9FFFB, (x + 1.0), 75.0, 3.0, 5.0); } }
    }

    private static void scenes7(Px g, double t, K k) {
        Art.r(g, (int) (k.a((-0.6))), 0.0, 0.0, 100.0, 100.0);
        for (double y = 0.0; (y < 100.0); y += 14.0) Art.r(g, (int) (k.a((-0.68))), 0.0, y, 100.0, 1.0);
        Art.cog(g, (int) 0xFFC47A4A, (int) (k.a((-0.6))), 16.0, 26.0, 11.0, t);
        Art.cog(g, (int) 0xFFA5613A, (int) (k.a((-0.6))), 84.0, 32.0, 14.0, ((-t) * 0.8));
        Art.cog(g, (int) (k.a(0.0)), (int) (k.a((-0.6))), 14.0, 70.0, 13.0, ((-t) * 0.9));
        Art.cog(g, (int) 0xFFC47A4A, (int) (k.a((-0.6))), 86.0, 74.0, 10.0, (t * 1.1));
        Art.r(g, (int) 0xFF8B5333, 0.0, 86.0, 100.0, 5.0);
        Art.r(g, (int) 0xFFD99868, 0.0, 86.0, 100.0, 1.0);
    }

    private static void scenes8(Px g, double t, K k) {
        Art.r(g, (int) (k.a((-0.65))), 0.0, 0.0, 100.0, 100.0);
        Art.r(g, (int) (k.a((-0.45))), 0.0, 82.0, 100.0, 18.0);
        { double[][] a8 = {{5.0, 66.0}, {77.0, 66.0}, {80.0, 50.0}}; for (int n9 = 0; n9 < a8.length; n9++) { double x = a8[n9][0]; double y = a8[n9][1]; Art.r(g, (int) 0xFFC3392E, x, y, 16.0, 16.0); Art.r(g, (int) 0xFFF1E9DF, x, (y + 6.0), 16.0, 4.0); Art.r(g, (int) 0xFF7C1F18, x, (y + 15.0), 16.0, 1.0); } }
        Art.r(g, (int) 0xFFE8DCC0, 12.0, 61.0, 1.0, 5.0);
        if (((Math.floor((t * 9.0)) % 2.0) != 0)) { Art.r(g, (int) 0xFFFFF2A0, 11.0, 58.0, 3.0, 3.0); Art.r(g, (int) 0xFFFF9A3A, 9.0, 57.0, 1.0, 1.0); Art.r(g, (int) 0xFFFF9A3A, 15.0, 59.0, 1.0, 1.0); }
        Art.cog(g, (int) 0xFF7F8A92, (int) (k.a((-0.65))), 20.0, 24.0, 9.0, (Math.floor((t * 2.0)) * 0.3));
        Art.cog(g, (int) 0xFF5F6A72, (int) (k.a((-0.65))), 80.0, 22.0, 11.0, (Math.sin((t * 9.0)) * 0.08));
    }

    private static void scenes9(Px g, double t, K k) {
        Art.r(g, (int) 0xFF4A3320, 0.0, 0.0, 100.0, 100.0);
        for (double x = 0.0; (x < 100.0); x += 12.0) Art.r(g, (int) 0xFF3C2918, x, 0.0, 1.0, 100.0);
        Art.r(g, (int) 0xFF1C2A4A, 10.0, 24.0, 18.0, 18.0);
        Art.r(g, (int) 0xFFE9D9A0, 21.0, 27.0, 4.0, 4.0);
        Art.r(g, (int) 0xFF7A5430, 18.0, 24.0, 2.0, 18.0);
        Art.r(g, (int) 0xFF7A5430, 10.0, 32.0, 18.0, 2.0);
        Art.r(g, (int) 0xFF7A5430, 72.0, 28.0, 24.0, 2.0);
        { double[][] a9 = {{74.0, 0xFFB5483A}, {80.0, 0xFF4F8A5F}, {86.0, 0xFFC9A15A}}; for (int n10 = 0; n10 < a9.length; n10++) { double x = a9[n10][0]; double c = a9[n10][1]; Art.r(g, (int) c, x, 22.0, 4.0, 6.0); } }
        Art.r(g, (int) 0xFF8A8078, 66.0, 54.0, 30.0, 32.0);
        Art.r(g, (int) 0xFF17100C, 72.0, 62.0, 18.0, 24.0);
        double f = (Math.floor((t * 8.0)) % 3.0);
        Art.r(g, (int) 0xFFFF8A2A, 75.0, (74.0 - f), 12.0, (12.0 + f));
        Art.r(g, (int) 0xFFFFE07A, 78.0, 79.0, 6.0, 7.0);
        Art.r(g, (int) 0xFF6D4A2B, 0.0, 86.0, 100.0, 14.0);
        Art.r(g, (int) 0xFFA5432F, 8.0, 88.0, 46.0, 6.0);
    }

    private static void scenes10(Px g, double t, K k) {
        Art.r(g, (int) 0xFF251611, 0.0, 0.0, 100.0, 100.0);
        Art.disc(g, (int) 0xFF5A2510, 82.0, 58.0, 22.0);
        Art.r(g, (int) 0xFF5D5650, 66.0, 34.0, 34.0, 52.0);
        Art.r(g, (int) 0xFF17100C, 72.0, 52.0, 24.0, 24.0);
        double f = (Math.floor((t * 9.0)) % 3.0);
        Art.r(g, (int) 0xFFFF7A1A, 74.0, (62.0 - f), 20.0, (14.0 + f));
        Art.r(g, (int) 0xFFFFE07A, 79.0, 68.0, 10.0, 8.0);
        Art.r(g, (int) 0xFF8D929A, 6.0, 66.0, 26.0, 7.0);
        Art.r(g, (int) 0xFF8D929A, 2.0, 67.0, 5.0, 4.0);
        Art.r(g, (int) 0xFF6B7078, 13.0, 73.0, 12.0, 6.0);
        Art.r(g, (int) 0xFF6B7078, 8.0, 79.0, 22.0, 6.0);
        Art.r(g, (int) 0xFFFFB050, 14.0, 64.0, 12.0, 2.0);
        for (double i = 0.0; (i < 7.0); i++) { double q = (((t * 1.6) + Art.rnd(i)) % 1.0); Art.r(g, (int) 0xFFFFD36A, (20.0 + (((Art.rnd((i + 9.0)) - 0.5) * 50.0) * q)), ((62.0 - (q * 26.0)) + ((q * q) * 24.0)), 1.0, 1.0); }
        Art.r(g, (int) 0xFF3A241B, 0.0, 86.0, 100.0, 14.0);
    }

    private static void scenes11(Px g, double t, K k) {
        Art.tri(g, (int) (k.a((-0.2))), 26.0, 44.0, 50.0, 1.3);
        Art.tri(g, (int) (k.a((-0.3))), 80.0, 38.0, 52.0, 1.2);
        Art.r(g, (int) (k.a((-0.5))), 0.0, 78.0, 100.0, 22.0);
        for (double i = 0.0; (i < 12.0); i++) Art.r(g, (int) 0xFF4A3222, (((((i * 10.0) - ((t * 34.0) % 10.0)) + 100.0) % 110.0) - 6.0), 86.0, 5.0, 7.0);
        Art.r(g, (int) 0xFFC3C7CC, 0.0, 85.0, 100.0, 2.0);
        Art.r(g, (int) 0xFFC3C7CC, 0.0, 91.0, 100.0, 2.0);
        for (double i = 0.0; (i < 6.0); i++) { double q = (((t * 0.35) + (i / 6.0)) % 1.0); Art.disc(g, (int) (Art.mix(Art.rgb(240.0, 240.0, 240.0), Art.rgb(120.0, 100.0, 90.0), q)), (double) Math.round((80.0 - (q * 76.0))), (double) Math.round((34.0 - (q * 20.0))), (3.0 + Math.floor((q * 6.0)))); }
    }

    private static void scenes12(Px g, double t, K k) {
        Art.disc(g, (int) 0xFFFFF0B0, 78.0, 20.0, 9.0);
        { double[] a10 = {0.0, 1.0, 2.0, 3.0}; for (int n11 = 0; n11 < a10.length; n11++) { double i = a10[n11]; Art.cloud(g, (int) (((i % 2.0) != 0) ? 0xFFE6F1FF : 0xFFFFFFFF), (110.0 - (((t * (5.0 + (i * 2.0))) + (i * 37.0)) % 140.0)), (20.0 + (i * 18.0))); } }
        double b = (double) Math.round((Math.sin(t) * 2.0));
        Art.r(g, (int) 0xFFB5483A, 6.0, (62.0 + b), 20.0, 8.0);
        Art.r(g, (int) 0xFFD9745F, 8.0, (60.0 + b), 16.0, 3.0);
        Art.r(g, (int) 0xFF6D4A2B, 10.0, (74.0 + b), 12.0, 4.0);
        Art.cloud(g, (int) 0xFFFFFFFF, 60.0, 88.0);
        Art.cloud(g, (int) 0xFFE6F1FF, 10.0, 92.0);
        Art.cloud(g, (int) 0xFFFFFFFF, 36.0, 94.0);
    }

    private static void scenes13(Px g, double t, K k) {
        Art.disc(g, (int) 0xFFFFF3C4, 50.0, 40.0, 32.0);
        Art.cloud(g, (int) 0xFFFFFFFF, (((t * 5.0) % 130.0) - 25.0), 22.0);
        Art.cloud(g, (int) 0xFFFFFFFF, ((((t * 4.0) + 70.0) % 130.0) - 25.0), 60.0);
        Art.r(g, (int) 0xFF8A6A42, 0.0, 58.0, 20.0, 42.0);
        Art.r(g, (int) 0xFFA5814F, 0.0, 58.0, 22.0, 4.0);
        Art.r(g, (int) 0xFF8A6A42, 80.0, 46.0, 20.0, 54.0);
        Art.r(g, (int) 0xFFA5814F, 77.0, 46.0, 23.0, 4.0);
        Art.r(g, (int) 0xFF5F4326, 82.0, 41.0, 16.0, 5.0);
        Art.r(g, (int) 0xFFF7EFDC, 85.0, 37.0, 4.0, 5.0);
        Art.r(g, (int) 0xFFF7EFDC, 91.0, 38.0, 4.0, 4.0);
        Art.r(g, (int) 0xFF6F9A4A, 0.0, 56.0, 20.0, 2.0);
    }

    private static void scenes14(Px g, double t, K k) {
        Art.r(g, (int) 0xFF2B3042, 0.0, 0.0, 100.0, 100.0);
        { double[][] a11 = {{(-4.0), 14.0}, {22.0, 8.0}, {52.0, 12.0}, {78.0, 9.0}}; for (int n12 = 0; n12 < a11.length; n12++) { double i = n12; double x = a11[n12][0]; double y = a11[n12][1]; Art.r(g, (int) (((i % 2.0) != 0) ? 0xFF4B5268 : 0xFF596178), x, y, 34.0, 12.0); Art.r(g, (int) (((i % 2.0) != 0) ? 0xFF4B5268 : 0xFF596178), (x + 6.0), (y - 5.0), 18.0, 5.0); } }
        for (double i = 0.0; (i < 26.0); i++) Art.r(g, (int) 0xFF8FA6CC, ((Art.rnd(i) * 104.0) - ((((t * 60.0) + (i * 13.0)) % 100.0) * 0.1)), (24.0 + (((t * 90.0) + (Art.rnd((i + 5.0)) * 76.0)) % 66.0)), 1.0, 4.0);
        if (((t % 1.9) < 0.16)) Art.bolt(g, (int) 0xFFFFF6A8, 16.0, 24.0);
        if ((((t + 0.8) % 2.3) < 0.16)) Art.bolt(g, (int) 0xFFFFF6A8, 88.0, 22.0);
        Art.r(g, (int) 0xFF1B1F2C, 0.0, 86.0, 100.0, 14.0);
        Art.r(g, (int) 0xFFC98F4A, 77.0, 72.0, 2.0, 14.0);
        Art.r(g, (int) 0xFFC98F4A, 76.0, 70.0, 4.0, 3.0);
    }

    private static void scenes15(Px g, double t, K k) {
        Art.disc(g, (int) (k.a(0.35)), 50.0, 46.0, 34.0);
        D1 b = i -> (double) Math.round((Math.sin(((t * 1.2) + (i * 1.7))) * 3.0));
        Art.isle(g, (int) 0xFF6FAE5C, (int) 0xFF7A7088, 3.0, (60.0 + b.a(0.0)), 26.0);
        Art.isle(g, (int) 0xFF6FAE5C, (int) 0xFF7A7088, 72.0, (46.0 + b.a(1.0)), 26.0);
        Art.isle(g, (int) 0xFF6FAE5C, (int) 0xFF7A7088, 36.0, (88.0 + b.a(2.0)), 28.0);
        Art.isle(g, (int) 0xFF8B80A0, (int) 0xFF6A6078, 16.0, (22.0 + b.a(3.0)), 14.0);
        Art.isle(g, (int) 0xFF8B80A0, (int) 0xFF6A6078, 70.0, (16.0 + b.a(4.0)), 12.0);
        Art.pine(g, (int) 0xFF3F7A44, 84.0, (46.0 + b.a(1.0)), 14.0);
    }

    private static void scenes16(Px g, double t, K k) {
        Art.r(g, (int) 0xFF0A0B1E, 0.0, 0.0, 100.0, 100.0);
        for (double i = 0.0; (i < 36.0); i++) Art.r(g, (int) ((Math.sin(((t * 2.0) + i)) > 0.2) ? 0xFFFFFFFF : 0xFF6C78C8), (Art.rnd(i) * 100.0), (Art.rnd((i + 60.0)) * 100.0), 1.0, 1.0);
        Art.disc(g, (int) (k.a((-0.15))), 18.0, 78.0, 20.0);
        Art.disc(g, (int) (k.a(0.1)), 14.0, 73.0, 11.0);
        Art.disc(g, (int) 0xFFE08A5A, 84.0, 24.0, 9.0);
        Art.r(g, (int) 0xFFF2B58C, 77.0, 22.0, 14.0, 2.0);
        double a = (t * 0.7);
        Art.disc(g, (int) 0xFFCFD6E6, (double) Math.round((84.0 + (Math.cos(a) * 15.0))), (double) Math.round((24.0 + (Math.sin(a) * 7.0))), 2.0);
        double q = ((t * 0.5) % 1.0);
        if ((q < 0.4)) for (double i = 0.0; (i < 8.0); i++) Art.r(g, (int) 0xFFFFFFFF, ((90.0 - (q * 160.0)) + (i * 2.0)), ((50.0 + (q * 60.0)) - i), 2.0, 1.0);
    }

    private static void scenes17(Px g, double t, K k) {
        Art.r(g, (int) 0xFF0C0E1A, 0.0, 0.0, 100.0, 100.0);
        for (double i = 0.0; (i < 26.0); i++) Art.r(g, (int) 0xFFDFE6F5, (Art.rnd(i) * 100.0), (Art.rnd((i + 60.0)) * 60.0), 1.0, 1.0);
        Art.disc(g, (int) 0xFF3A78C8, 78.0, 22.0, 12.0);
        Art.r(g, (int) 0xFF59A85C, 72.0, 16.0, 7.0, 6.0);
        Art.r(g, (int) 0xFF59A85C, 80.0, 24.0, 6.0, 5.0);
        Art.r(g, (int) 0xFFFFFFFF, 70.0, 28.0, 9.0, 2.0);
        Art.r(g, (int) 0xFFAAB3C6, 0.0, 76.0, 100.0, 24.0);
        Art.r(g, (int) 0xFFD5DCEA, 0.0, 76.0, 100.0, 2.0);
        { double[][] a12 = {{12.0, 84.0, 9.0}, {58.0, 90.0, 12.0}, {88.0, 82.0, 7.0}}; for (int n13 = 0; n13 < a12.length; n13++) { double x = a12[n13][0]; double y = a12[n13][1]; double r = a12[n13][2]; Art.r(g, (int) 0xFF7F889C, (x - r), y, (r * 2.0), 4.0); Art.r(g, (int) 0xFFD5DCEA, (x - r), (y + 4.0), (r * 2.0), 1.0); } }
        Art.tri(g, (int) 0xFF8791A6, 28.0, 58.0, 20.0, 0.8);
    }

    private static void scenes18(Px g, double t, K k) {
        Art.r(g, (int) 0xFF120A1C, 0.0, 0.0, 100.0, 100.0);
        for (double i = 0.0; (i < 22.0); i++) Art.r(g, (int) 0xFF6A4A86, (Art.rnd(i) * 100.0), (Art.rnd((i + 60.0)) * 70.0), 1.0, 1.0);
        { double[][] a13 = {{6.0, 34.0, 11.0}, {20.0, 50.0, 9.0}, {74.0, 44.0, 10.0}, {87.0, 26.0, 12.0}}; for (int n14 = 0; n14 < a13.length; n14++) { double x = a13[n14][0]; double y = a13[n14][1]; double w = a13[n14][2]; Art.r(g, (int) 0xFF241A33, x, y, w, 60.0); Art.r(g, (int) 0xFF3A2A50, x, y, w, 2.0); Art.r(g, (int) 0xFFFF9AF0, ((x + (w / 2.0)) - 2.0), ((y - 5.0) + (Math.sin(((t * 2.0) + x)) * 1.5)), 3.0, 3.0); } }
        Art.r(g, (int) 0xFFD8D79A, 0.0, 82.0, 100.0, 18.0);
        Art.r(g, (int) 0xFFB9B87C, 0.0, 88.0, 100.0, 2.0);
        for (double i = 0.0; (i < 26.0); i++) { double w = (3.0 + ((Math.abs(Math.sin(((t * 2.0) + (i * 0.5)))) * 7.0) * Math.sin(((i / 26.0) * Math.PI)))); Art.r(g, (int) 0xFFC65CF0, (50.0 - w), (10.0 + (i * 3.0)), (w * 2.0), 3.0); }
    }

    private static void scenes19(Px g, double t, K k) {
        Art.r(g, (int) 0xFF2A0E0A, 0.0, 0.0, 100.0, 100.0);
        Art.tri(g, (int) 0xFF4A2018, 50.0, 34.0, 60.0, 1.1);
        Art.r(g, (int) 0xFFFF8A2A, 42.0, 38.0, 17.0, 4.0);
        for (double i = 0.0; (i < 12.0); i++) { double q = (((t * 0.9) + Art.rnd(i)) % 1.0); Art.r(g, (int) ((q < 0.5) ? 0xFFFFE07A : 0xFFFF6A1A), (50.0 + (((Art.rnd((i + 5.0)) - 0.5) * 80.0) * q)), ((38.0 - (q * 70.0)) + ((q * q) * 74.0)), 3.0, 3.0); }
        { double[][] a14 = {{36.0, 54.0}, {62.0, 60.0}, {48.0, 46.0}}; for (int n15 = 0; n15 < a14.length; n15++) { double x = a14[n15][0]; double y = a14[n15][1]; Art.r(g, (int) 0xFFFF6A1A, x, y, 3.0, 34.0); } }
        Art.r(g, (int) 0xFFE0480F, 0.0, 84.0, 100.0, 16.0);
        for (double i = 0.0; (i < 8.0); i++) Art.r(g, (int) 0xFFFFC04A, ((((i * 14.0) + (t * 6.0)) % 110.0) - 6.0), (86.0 + ((i % 3.0) * 4.0)), 7.0, 1.0);
    }

    private static void bg0(Px g, double t, K k) {
        Art.sky(g, k, (-0.95), (-0.66));
        Art.stars(g, t, (int) 0xFFE8B8C4, 70.0);
        Art.moon(g, k, 64.0, (-0.34));
        { double[][] a15 = {{110.0, 40.0, 9.0}, {170.0, 96.0, 12.0}, {152.0, 34.0, 5.0}, {96.0, 92.0, 7.0}}; for (int n16 = 0; n16 < a15.length; n16++) { double x = a15[n16][0]; double y = a15[n16][1]; double r = a15[n16][2]; Art.disc(g, (int) (k.a((-0.4))), x, y, r); } }
        Art.ground(g, (int) 0xFF2A0D1A, 178.0, 5.0, 0.0);
        { double[][] a16 = {{18.0, 26.0}, {44.0, 18.0}, {238.0, 24.0}, {262.0, 30.0}, {8.0, 34.0}, {286.0, 20.0}}; for (int n17 = 0; n17 < a16.length; n17++) { double x = a16[n17][0]; double s = a16[n17][1]; Art.pine(g, (int) 0xFF1C0913, x, 192.0, s); } }
        Art.ground(g, (int) 0xFF12060D, 197.0, 2.0, 1.0);
        { double[][] a17 = {{30.0, 188.0}, {62.0, 192.0}, {208.0, 190.0}, {246.0, 187.0}}; for (int n18 = 0; n18 < a17.length; n18++) { double x = a17[n18][0]; double y = a17[n18][1]; Art.grave(g, x, y); } }
        for (double i = 0.0; (i < 5.0); i++) { double x = ((((t * (9.0 + i)) + (i * 67.0)) % 440.0) - 20.0); double y = ((14.0 + (i * 13.0)) + (Math.sin(((t * 2.0) + i)) * 4.0)); double f = (Math.floor(((t * 7.0) + i)) % 2.0); Art.r(g, (int) 0xFF0B0509, x, y, 2.0, 2.0); Art.r(g, (int) 0xFF0B0509, (x - 3.0), (y - f), 3.0, 1.0); Art.r(g, (int) 0xFF0B0509, (x + 2.0), (y - f), 3.0, 1.0); }
    }

    private static void bg1(Px g, double t, K k) {
        Art.sky(g, k, (-0.88), (-0.6));
        Art.moon(g, k, 62.0, (-0.35));
        { double[][] a18 = {{14.0, 9.0}, {46.0, 6.0}, {232.0, 7.0}, {262.0, 10.0}}; for (int n19 = 0; n19 < a18.length; n19++) { double x = a18[n19][0]; double w = a18[n19][1]; Art.r(g, (int) (k.a((-0.78))), x, 0.0, w, 200.0); Art.disc(g, (int) (k.a((-0.72))), (x + 4.0), 8.0, 22.0); Art.disc(g, (int) (k.a((-0.66))), (x - 6.0), 26.0, 12.0); } }
        Art.ground(g, (int) (k.a((-0.7))), 180.0, 4.0, 0.0);
        Art.ground(g, (int) 0xFF0D1A0E, 197.0, 2.0, 2.0);
        for (double i = 0.0; (i < 14.0); i++) { double x = (Art.rnd(i) * 270.0); double y = 196.0; { double[] a19 = {(-2.0), 0.0, 2.0}; for (int n20 = 0; n20 < a19.length; n20++) { double o = a19[n20]; Art.r(g, (int) (k.a((-0.45))), (x + o), ((y - 5.0) + Math.abs(o)), 1.0, 6.0); } } if (((i % 3.0) == 0.0)) { Art.r(g, (int) 0xFFE8D8C8, x, (y - 3.0), 1.0, 4.0); Art.r(g, (int) 0xFFD2524A, (x - 2.0), (y - 5.0), 5.0, 2.0); } }
        for (double i = 0.0; (i < 16.0); i++) if ((Math.sin(((t * 2.0) + (i * 2.0))) > 0.0)) Art.r(g, (int) 0xFFF6FFA0, ((Art.rnd((i + 4.0)) * 270.0) + (Math.sin((t + i)) * 5.0)), ((60.0 + (Art.rnd(i) * 120.0)) + (Math.cos(((t * 0.8) + i)) * 6.0)), 2.0, 2.0);
    }

    private static void bg2(Px g, double t, K k) {
        Art.sky(g, k, (-0.95), (-0.6));
        Art.stars(g, t, (int) 0xFFE6DCFF, 90.0);
        Art.peaks(g, (int) (k.a((-0.62))), (int) (k.a(0.3)), new double[][]{{40.0, 96.0, 1.0}, {226.0, 84.0, 1.1}, {130.0, 110.0, 1.2}});
        Art.peaks(g, (int) (k.a((-0.75))), (int) 0.0, new double[][]{{10.0, 140.0, 1.4}, {180.0, 146.0, 1.6}, {270.0, 136.0, 1.3}});
        Art.ground(g, (int) 0xFF110C1E, 196.0, 3.0, 0.0);
        { double[][] a20 = {{0.0, 12.0}, {90.0, 5.0}, {190.0, 14.0}, {240.0, 4.0}}; for (int n21 = 0; n21 < a20.length; n21++) { double x = a20[n21][0]; double y = a20[n21][1]; Art.r(g, (int) (k.a((-0.7))), x, y, 60.0, 12.0); Art.r(g, (int) (k.a((-0.7))), (x + 10.0), (y - 5.0), 34.0, 6.0); } }
        if (((t % 4.0) < 0.14)) { Art.r(g, (int) 0xFFFFFFFF, 224.0, 16.0, 3.0, 24.0); Art.r(g, (int) 0xFFFFFFFF, 219.0, 38.0, 3.0, 20.0); Art.r(g, (int) 0xFFFFFFFF, 219.0, 38.0, 8.0, 2.0); }
        if ((((t + 2.0) % 5.0) < 0.12)) { Art.r(g, (int) 0xFFEFE4FF, 34.0, 18.0, 3.0, 26.0); Art.r(g, (int) 0xFFEFE4FF, 38.0, 42.0, 3.0, 18.0); }
    }

    private static void bg3(Px g, double t, K k) {
        Art.sky(g, k, (-0.95), (-0.7));
        Art.stars(g, t, (int) 0xFFDFE6F2, 60.0);
        Art.moon(g, q -> 0xFFDFE4EE, 60.0, 0.0);
        Art.disc(g, (int) 0xFFC3CAD8, 112.0, 48.0, 10.0);
        Art.disc(g, (int) 0xFFC3CAD8, 168.0, 92.0, 13.0);
        Art.disc(g, (int) 0xFFC3CAD8, 150.0, 30.0, 5.0);
        Art.ground(g, (int) 0xFF232A36, 178.0, 5.0, 1.0);
        { double[][] a21 = {{12.0, 60.0}, {34.0, 40.0}, {58.0, 28.0}, {214.0, 34.0}, {238.0, 52.0}, {262.0, 66.0}}; for (int n22 = 0; n22 < a21.length; n22++) { double x = a21[n22][0]; double s = a21[n22][1]; Art.pine(g, (int) 0xFF161B25, x, 194.0, s); } }
        Art.ground(g, (int) 0xFF0C0F16, 197.0, 2.0, 0.0);
    }

    private static void bg4(Px g, double t, K k) {
        Art.sky(g, k, (-0.85), (-0.35));
        Art.disc(g, (int) 0xFFF3DC92, 214.0, 40.0, 15.0);
        Art.peaks(g, (int) (k.a((-0.45))), (int) (k.a(0.35)), new double[][]{{30.0, 70.0, 0.8}, {140.0, 40.0, 0.9}, {246.0, 80.0, 0.8}});
        Art.peaks(g, (int) (k.a((-0.62))), (int) 0.0, new double[][]{{84.0, 120.0, 1.3}, {200.0, 126.0, 1.4}});
        { double[] a22 = {12.0, 34.0, 226.0, 250.0, 268.0}; for (int n23 = 0; n23 < a22.length; n23++) { double i = n23; double x = a22[n23]; Art.pine(g, (int) (k.a((-0.78))), x, 194.0, (26.0 + ((i % 3.0) * 8.0))); } }
        Art.ground(g, (int) 0xFF15170C, 196.0, 3.0, 0.0);
        { double[][] a23 = {{50.0, 190.0, 14.0}, {206.0, 192.0, 18.0}}; for (int n24 = 0; n24 < a23.length; n24++) { double x = a23[n24][0]; double y = a23[n24][1]; double w = a23[n24][2]; Art.r(g, (int) 0xFF54524A, x, y, w, 9.0); Art.r(g, (int) 0xFF7A776A, (x + 1.0), y, (w - 3.0), 2.0); } }
    }

    private static void bg5(Px g, double t, K k) {
        Art.sky(g, k, (-0.92), (-0.45));
        Art.stars(g, t, (int) 0xFFFFFFFF, 40.0);
        { double[] a24 = {0xFF6FE3C4, 0xFF8FD7FF, 0xFFB9A6FF}; for (int n25 = 0; n25 < a24.length; n25++) { double b = n25; double c = a24[n25]; g.alpha = 0.5; for (double x = 0.0; (x < 400.0); x += 3.0) Art.r(g, (int) c, x, ((24.0 + (b * 16.0)) + (Math.sin((((x * 0.03) + (t * 0.7)) + b)) * 10.0)), 3.0, 9.0); g.alpha = 1.0; } }
        Art.peaks(g, (int) 0xFF3B7BA0, (int) 0xFFE8F6FF, new double[][]{{26.0, 110.0, 0.7}, {232.0, 104.0, 0.8}, {150.0, 126.0, 1.0}});
        Art.ground(g, (int) 0xFFB8DEF0, 188.0, 4.0, 0.0);
        Art.ground(g, (int) 0xFFE8F6FF, 198.0, 2.0, 1.0);
        { double[][] a25 = {{14.0, 52.0}, {52.0, 26.0}, {222.0, 34.0}, {258.0, 56.0}}; for (int n26 = 0; n26 < a25.length; n26++) { double x = a25[n26][0]; double h = a25[n26][1]; Art.tri(g, (int) 0xFF8FD0EE, x, (200.0 - h), h, 0.2); Art.r(g, (int) 0xFFFFFFFF, x, (202.0 - h), 1.0, (h - 8.0)); } }
    }

    private static void bg6(Px g, double t, K k) {
        Art.r(g, (int) 0xFF1D0714, 0.0, 0.0, 400.0, 225.0);
        for (double i = 0.0; (i < 40.0); i++) Art.r(g, (int) (((i % 2.0) != 0) ? 0xFF4A1230 : 0xFF3A0D26), (i * 10.0), 0.0, 10.0, (8.0 + (Art.rnd(i) * 26.0)));
        { double[][] a26 = {{16.0, 12.0}, {62.0, 6.0}, {222.0, 7.0}, {256.0, 13.0}}; for (int n27 = 0; n27 < a26.length; n27++) { double x = a26[n27][0]; double w = a26[n27][1]; Art.r(g, (int) 0xFFFF7A22, x, 0.0, w, 196.0); Art.r(g, (int) 0xFFFFC04A, (x + 2.0), (((t * 26.0) + x) % 190.0), 3.0, 14.0); Art.r(g, (int) 0xFFE0480F, x, 0.0, 2.0, 196.0); } }
        Art.ground(g, (int) 0xFF4A1230, 190.0, 4.0, 0.0);
        Art.ground(g, (int) 0xFFE0480F, 204.0, 1.0, (t * 0.3));
        { double[][] a27 = {{40.0, 184.0}, {208.0, 186.0}}; for (int n28 = 0; n28 < a27.length; n28++) { double i = n28; double x = a27[n28][0]; double y = a27[n28][1]; double f = (Math.floor(((t * 7.0) + i)) % 3.0); Art.r(g, (int) 0xFF37D5CF, x, ((y - 6.0) - f), 7.0, (12.0 + f)); Art.r(g, (int) 0xFFC9FFFB, (x + 2.0), y, 3.0, 6.0); } }
    }

    private static void bg7(Px g, double t, K k) {
        Art.r(g, (int) (k.a((-0.86))), 0.0, 0.0, 400.0, 225.0);
        for (double y = 0.0; (y < 200.0); y += 20.0) Art.r(g, (int) (k.a((-0.9))), 0.0, y, 400.0, 1.0);
        CF cg = (c, v) -> { double x = v[0]; double y = v[1]; double r = v[2]; double a = v[3]; for (double i = 0.0; (i < 12.0); i++) { double b = (a + ((i * Math.PI) / 6.0)); Art.r(g, (int) c, ((x + (Math.cos(b) * (r + 2.0))) - 3.0), ((y + (Math.sin(b) * (r + 2.0))) - 3.0), 7.0, 7.0); } Art.disc(g, (int) c, x, y, r); Art.disc(g, (int) (k.a((-0.86))), x, y, Math.floor((r * 0.45))); Art.disc(g, (int) c, x, y, 4.0); };
        cg.a((int) (k.a((-0.7))), 137.0, 70.0, 56.0, (t * 0.15));
        cg.a((int) (k.a((-0.62))), 32.0, 150.0, 26.0, ((-t) * 0.3));
        cg.a((int) 0xFF4A2C1C, 246.0, 150.0, 30.0, (t * 0.25));
        cg.a((int) 0xFF3F261A, 226.0, 40.0, 20.0, ((-t) * 0.4));
        Art.ground(g, (int) 0xFF5C3722, 197.0, 0.0, 0.0);
        Art.r(g, (int) 0xFF8B5333, 0.0, 197.0, 400.0, 2.0);
    }

    private static void bg8(Px g, double t, K k) {
        Art.r(g, (int) (k.a((-0.88))), 0.0, 0.0, 400.0, 225.0);
        for (double i = 0.0; (i < 28.0); i++) Art.r(g, (int) (k.a((((i % 2.0) != 0) ? (-0.82) : (-0.85)))), (i * 15.0), (60.0 + (Art.rnd(i) * 80.0)), 15.0, 150.0);
        { double[][] a28 = {{8.0, 170.0}, {24.0, 170.0}, {16.0, 154.0}, {232.0, 166.0}, {250.0, 166.0}, {241.0, 150.0}}; for (int n29 = 0; n29 < a28.length; n29++) { double x = a28[n29][0]; double y = a28[n29][1]; Art.r(g, (int) 0xFFA5332A, x, y, 16.0, 27.0); Art.r(g, (int) 0xFFE8DFD2, x, (y + 8.0), 16.0, 6.0); Art.r(g, (int) 0xFF6E1C16, (x + 15.0), y, 1.0, 27.0); } }
        Art.ground(g, (int) 0xFF131A09, 197.0, 1.0, 0.0);
        if (((Math.floor((t * 9.0)) % 2.0) != 0)) Art.r(g, (int) 0xFFFFF2A0, 23.0, 149.0, 3.0, 3.0);
        { double[][] a29 = {{190.0, 188.0}, {70.0, 190.0}}; for (int n30 = 0; n30 < a29.length; n30++) { double x = a29[n30][0]; double y = a29[n30][1]; Art.r(g, (int) 0xFF5F6A72, x, y, 14.0, 6.0); Art.r(g, (int) 0xFF8B98A2, x, y, 14.0, 2.0); } }
        Art.r(g, (int) 0xFFFFE9A8, 137.0, 0.0, 1.0, 14.0);
        Art.disc(g, (int) (k.a((-0.72))), 137.0, 40.0, 46.0);
    }

    private static void bg9(Px g, double t, K k) {
        Art.r(g, (int) 0xFF3A2716, 0.0, 0.0, 400.0, 225.0);
        for (double x = 0.0; (x < 400.0); x += 22.0) Art.r(g, (int) 0xFF2E1E10, x, 0.0, 2.0, 196.0);
        Art.r(g, (int) 0xFF2E1E10, 0.0, 60.0, 400.0, 3.0);
        Art.r(g, (int) 0xFF16203C, 100.0, 24.0, 74.0, 74.0);
        Art.disc(g, (int) 0xFFF3E6B8, 156.0, 44.0, 9.0);
        Art.stars(g, t, (int) 0xFF3A2716, 0.0);
        Art.r(g, (int) 0xFF7A5430, 97.0, 21.0, 80.0, 4.0);
        Art.r(g, (int) 0xFF7A5430, 97.0, 95.0, 80.0, 5.0);
        Art.r(g, (int) 0xFF7A5430, 97.0, 21.0, 4.0, 78.0);
        Art.r(g, (int) 0xFF7A5430, 173.0, 21.0, 4.0, 78.0);
        Art.r(g, (int) 0xFF8A8078, 222.0, 130.0, 52.0, 68.0);
        Art.r(g, (int) 0xFFA39990, 218.0, 126.0, 60.0, 6.0);
        Art.r(g, (int) 0xFF17100C, 232.0, 148.0, 32.0, 50.0);
        double f = (Math.floor((t * 8.0)) % 4.0);
        Art.r(g, (int) 0xFFFF8A2A, 238.0, (176.0 - f), 20.0, (20.0 + f));
        Art.r(g, (int) 0xFFFFE07A, 243.0, 184.0, 10.0, 12.0);
        { double[][] a30 = {{12.0, 130.0}, {12.0, 90.0}}; for (int n31 = 0; n31 < a30.length; n31++) { double x = a30[n31][0]; double y = a30[n31][1]; Art.r(g, (int) 0xFF7A5430, x, y, 46.0, 3.0); { double[] a31 = {0.0, 9.0, 18.0, 30.0}; for (int n32 = 0; n32 < a31.length; n32++) { double i = n32; double o = a31[n32]; Art.r(g, (int) (Art.pick(i, 0xFFB5483A, 0xFF4F8A5F, 0xFFC9A15A, 0xFF5A7AB0)), ((x + 3.0) + o), (y - 9.0), 6.0, 9.0); } } } }
        Art.r(g, (int) 0xFF6D4A2B, 0.0, 197.0, 400.0, 30.0);
        for (double x = 0.0; (x < 400.0); x += 34.0) Art.r(g, (int) 0xFF5A3C22, x, 197.0, 1.0, 30.0);
        Art.r(g, (int) 0xFFA5432F, 60.0, 200.0, 150.0, 8.0);
    }

    private static void bg10(Px g, double t, K k) {
        Art.r(g, (int) 0xFF1C110D, 0.0, 0.0, 400.0, 225.0);
        for (double y = 0.0; (y < 200.0); y += 12.0) for (double x = (((y % 24.0) != 0) ? 0.0 : (-14.0)); (x < 400.0); x += 28.0) Art.r(g, (int) 0xFF241712, x, y, 27.0, 11.0);
        Art.disc(g, (int) 0xFF4A2010, 137.0, 90.0, 72.0);
        Art.disc(g, (int) 0xFF6B2C12, 137.0, 100.0, 50.0);
        Art.r(g, (int) 0xFF4C4640, 218.0, 110.0, 56.0, 90.0);
        Art.r(g, (int) 0xFF17100C, 228.0, 140.0, 36.0, 40.0);
        double f = (Math.floor((t * 9.0)) % 4.0);
        Art.r(g, (int) 0xFFFF7A1A, 231.0, (158.0 - f), 30.0, (22.0 + f));
        Art.r(g, (int) 0xFFFFE07A, 238.0, 168.0, 16.0, 12.0);
        Art.r(g, (int) 0xFF8D929A, 14.0, 176.0, 40.0, 8.0);
        Art.r(g, (int) 0xFF8D929A, 6.0, 178.0, 10.0, 4.0);
        Art.r(g, (int) 0xFF5B6068, 26.0, 184.0, 16.0, 7.0);
        Art.r(g, (int) 0xFF5B6068, 18.0, 191.0, 32.0, 7.0);
        for (double i = 0.0; (i < 12.0); i++) { double q = (((t * 1.2) + Art.rnd(i)) % 1.0); Art.r(g, (int) 0xFFFFD36A, (36.0 + (((Art.rnd((i + 9.0)) - 0.5) * 90.0) * q)), ((174.0 - (q * 44.0)) + ((q * q) * 50.0)), 2.0, 2.0); }
        Art.ground(g, (int) 0xFF2A1A13, 198.0, 0.0, 0.0);
    }

    private static void bg11(Px g, double t, K k) {
        Art.sky(g, k, (-0.8), (-0.3));
        Art.peaks(g, (int) (k.a((-0.4))), (int) 0.0, new double[][]{{50.0, 100.0, 1.3}, {220.0, 92.0, 1.3}});
        Art.peaks(g, (int) (k.a((-0.55))), (int) 0.0, new double[][]{{130.0, 130.0, 2.0}});
        Art.ground(g, (int) (k.a((-0.68))), 178.0, 4.0, 0.0);
        for (double i = 0.0; (i < 9.0); i++) { double q = (((t * 0.12) + (i / 9.0)) % 1.0); Art.disc(g, (int) (Art.mix(Art.rgb(200.0, 190.0, 182.0), Art.rgb(90.0, 72.0, 62.0), q)), (double) Math.round((30.0 + (q * 250.0))), (double) Math.round(((60.0 - (q * 40.0)) + (Math.sin(i) * 8.0))), (6.0 + Math.floor((q * 12.0)))); }
        Art.r(g, (int) 0xFF1C1310, 0.0, 196.0, 400.0, 30.0);
        for (double x = (-20.0); (x < 400.0); x += 14.0) Art.r(g, (int) 0xFF4A3222, x, 199.0, 8.0, 9.0);
        Art.r(g, (int) 0xFFC3C7CC, 0.0, 199.0, 400.0, 2.0);
        Art.r(g, (int) 0xFFC3C7CC, 0.0, 206.0, 400.0, 2.0);
        double tr = (((t * 22.0) % 520.0) - 80.0);
        Art.r(g, (int) 0xFF5A2A22, tr, 184.0, 34.0, 12.0);
        Art.r(g, (int) 0xFF7A3A2E, (tr + 24.0), 176.0, 12.0, 10.0);
        Art.r(g, (int) 0xFFFFE07A, (tr + 27.0), 179.0, 5.0, 4.0);
        Art.r(g, (int) 0xFF5A2A22, (tr - 32.0), 186.0, 28.0, 10.0);
    }

    private static void bg12(Px g, double t, K k) {
        Art.sky(g, k, (-0.7), 0.1);
        Art.disc(g, (int) 0xFFFFF0B0, 214.0, 36.0, 15.0);
        CF cl = (c, v) -> { double x = v[0]; double y = v[1]; double s = v[2]; Art.r(g, (int) c, x, y, (30.0 * s), (6.0 * s)); Art.r(g, (int) c, (x + (5.0 * s)), (y - (5.0 * s)), (17.0 * s), (5.0 * s)); };
        for (double i = 0.0; (i < 7.0); i++) cl.a((int) (((i % 2.0) != 0) ? k.a(0.45) : k.a(0.6)), ((((t * (4.0 + i)) + (i * 71.0)) % 460.0) - 60.0), (30.0 + (i * 22.0)), (1.0 + (i % 2.0)));
        { double[][] a32 = {{26.0, 60.0}, {238.0, 120.0}}; for (int n33 = 0; n33 < a32.length; n33++) { double i = n33; double x = a32[n33][0]; double y = a32[n33][1]; double b = (y + (double) Math.round((Math.sin((t + (i * 2.0))) * 3.0))); Art.r(g, (int) 0xFFA33F33, (x - 16.0), b, 34.0, 11.0); Art.r(g, (int) 0xFFC9604F, (x - 12.0), (b - 3.0), 26.0, 4.0); Art.r(g, (int) 0xFF5A3C22, (x - 7.0), (b + 16.0), 16.0, 5.0); Art.r(g, (int) 0xFF2C1C10, (x - 6.0), (b + 11.0), 1.0, 5.0); Art.r(g, (int) 0xFF2C1C10, (x + 7.0), (b + 11.0), 1.0, 5.0); } }
        cl.a((int) 0xFFFFFFFF, (-10.0), 204.0, 3.0);
        cl.a((int) (k.a(0.75)), 60.0, 210.0, 3.0);
        cl.a((int) 0xFFFFFFFF, 150.0, 206.0, 3.0);
        cl.a((int) (k.a(0.75)), 232.0, 210.0, 3.0);
    }

    private static void bg13(Px g, double t, K k) {
        Art.sky(g, k, (-0.75), (-0.1));
        Art.moon(g, k, 58.0, 0.45);
        for (double i = 0.0; (i < 4.0); i++) { double x = ((((t * (4.0 + i)) + (i * 110.0)) % 460.0) - 40.0); Art.r(g, (int) (k.a(0.6)), x, (28.0 + (i * 26.0)), 34.0, 5.0); Art.r(g, (int) (k.a(0.6)), (x + 6.0), (24.0 + (i * 26.0)), 20.0, 4.0); }
        { double[][] a33 = {{0.0, 128.0, 40.0}, {226.0, 110.0, 60.0}}; for (int n34 = 0; n34 < a33.length; n34++) { double x = a33[n34][0]; double y = a33[n34][1]; double w = a33[n34][2]; Art.r(g, (int) 0xFF6B5232, x, y, w, 100.0); Art.r(g, (int) 0xFF8A6A42, x, y, w, 6.0); for (double i = 0.0; (i < 9.0); i++) Art.r(g, (int) 0xFF5A4428, (x + (Art.rnd(i) * (w - 8.0))), ((y + 10.0) + (i * 9.0)), 8.0, 3.0); } }
        Art.r(g, (int) 0xFF5F4326, 240.0, 103.0, 30.0, 8.0);
        { double[][] a34 = {{246.0, 98.0}, {254.0, 97.0}, {261.0, 99.0}}; for (int n35 = 0; n35 < a34.length; n35++) { double x = a34[n35][0]; double y = a34[n35][1]; Art.r(g, (int) 0xFFF7EFDC, x, y, 6.0, 6.0); } }
        Art.ground(g, (int) 0xFF3B2C18, 198.0, 2.0, 0.0);
    }

    private static void bg14(Px g, double t, K k) {
        for (double y = 0.0; (y < 23.0); y++) Art.r(g, (int) (Art.mix(Art.rgb(20.0, 22.0, 34.0), Art.rgb(58.0, 64.0, 88.0), Math.min(1.0, (y / 20.0)))), 0.0, (y * 10.0), 400.0, 10.0);
        { double[][] a35 = {{(-10.0), 14.0}, {50.0, 6.0}, {120.0, 16.0}, {190.0, 8.0}, {240.0, 18.0}}; for (int n36 = 0; n36 < a35.length; n36++) { double i = n36; double x = a35[n36][0]; double y = a35[n36][1]; double c = (((i % 2.0) != 0) ? 0xFF3A4058 : 0xFF464E68); Art.r(g, (int) c, x, y, 78.0, 20.0); Art.r(g, (int) c, (x + 12.0), (y - 9.0), 46.0, 10.0); } }
        Art.ground(g, (int) 0xFF171A26, 194.0, 3.0, 0.0);
        { double[][] a36 = {{24.0, 170.0}, {238.0, 166.0}}; for (int n37 = 0; n37 < a36.length; n37++) { double x = a36[n37][0]; double y = a36[n37][1]; Art.r(g, (int) 0xFFC98F4A, x, y, 3.0, 28.0); Art.r(g, (int) 0xFFE8B46A, (x - 1.0), (y - 3.0), 5.0, 4.0); } }
        if (((t % 2.7) < 0.14)) { Art.r(g, (int) 0x29FFFAC8, 0.0, 0.0, 400.0, 225.0); Art.r(g, (int) 0xFFFFF6A8, 24.0, 24.0, 4.0, 60.0); Art.r(g, (int) 0xFFFFF6A8, 18.0, 80.0, 4.0, 50.0); Art.r(g, (int) 0xFFFFF6A8, 23.0, 126.0, 3.0, 40.0); }
        if ((((t + 1.3) % 3.4) < 0.12)) { Art.r(g, (int) 0xFFFFF6A8, 244.0, 26.0, 4.0, 70.0); Art.r(g, (int) 0xFFFFF6A8, 239.0, 92.0, 3.0, 72.0); }
    }

    private static void bg15(Px g, double t, K k) {
        Art.sky(g, k, (-0.85), (-0.2));
        Art.moon(g, k, 58.0, 0.1);
        { double[][] a37 = {{6.0, 60.0, 40.0}, {28.0, 146.0, 54.0}, {214.0, 40.0, 34.0}, {228.0, 132.0, 48.0}, {84.0, 206.0, 90.0}}; for (int n38 = 0; n38 < a37.length; n38++) { double i = n38; double x = a37[n38][0]; double y = a37[n38][1]; double w = a37[n38][2]; double b = (y + (double) Math.round((Math.sin(((t * 0.9) + (i * 1.7))) * 3.0))); Art.r(g, (int) 0xFF5F9A4E, x, b, w, 5.0); for (double j = 0.0; (j < (w / 6.0)); j++) Art.r(g, (int) (k.a((-0.55))), (x + (j * 3.0)), ((b + 5.0) + (j * 3.0)), (w - (j * 6.0)), 3.0); } }
    }

    private static void bg16(Px g, double t, K k) {
        Art.r(g, (int) 0xFF070817, 0.0, 0.0, 400.0, 225.0);
        g.alpha = 0.5;
        for (double i = 0.0; (i < 90.0); i++) { double a = ((i * 0.22) + (t * 0.03)); double r = (i * 1.5); Art.disc(g, (int) (k.a((((i % 3.0) != 0) ? (-0.6) : (-0.45)))), (double) Math.round((137.0 + (Math.cos(a) * r))), (double) Math.round((108.0 + ((Math.sin(a) * r) * 0.6))), 7.0); }
        g.alpha = 1.0;
        for (double i = 0.0; (i < 150.0); i++) Art.r(g, (int) ((Math.sin(((t * 2.0) + i)) > 0.2) ? 0xFFFFFFFF : 0xFF6C78C8), (Art.rnd(i) * 400.0), (Art.rnd((i + 60.0)) * 225.0), 1.0, 1.0);
        Art.disc(g, (int) (k.a((-0.2))), 26.0, 186.0, 34.0);
        Art.disc(g, (int) (k.a(0.05)), 18.0, 178.0, 20.0);
        Art.disc(g, (int) 0xFFE08A5A, 244.0, 70.0, 14.0);
        Art.r(g, (int) 0xFFF2B58C, 232.0, 66.0, 24.0, 3.0);
        Art.disc(g, (int) 0xFFCFD6E6, (double) Math.round((244.0 + (Math.cos((t * 0.6)) * 24.0))), (double) Math.round((70.0 + (Math.sin((t * 0.6)) * 9.0))), 3.0);
    }

    private static void bg17(Px g, double t, K k) {
        Art.r(g, (int) 0xFF0A0C18, 0.0, 0.0, 400.0, 225.0);
        Art.stars(g, t, (int) 0xFFDFE6F5, 100.0);
        Art.disc(g, (int) 0xFF24528C, 137.0, 62.0, 50.0);
        Art.disc(g, (int) 0xFF2F69AE, 134.0, 59.0, 46.0);
        { double[][] a38 = {{112.0, 36.0, 26.0, 18.0}, {140.0, 58.0, 30.0, 16.0}, {106.0, 74.0, 18.0, 10.0}}; for (int n39 = 0; n39 < a38.length; n39++) { double x = a38[n39][0]; double y = a38[n39][1]; double w = a38[n39][2]; double h = a38[n39][3]; Art.r(g, (int) 0xFF4A8A4E, x, y, w, h); } }
        { double[][] a39 = {{104.0, 52.0, 34.0}, {138.0, 82.0, 26.0}, {126.0, 28.0, 20.0}}; for (int n40 = 0; n40 < a39.length; n40++) { double x = a39[n40][0]; double y = a39[n40][1]; double w = a39[n40][2]; Art.r(g, (int) 0xFFDFE8F5, x, y, w, 3.0); } }
        Art.peaks(g, (int) 0xFF5A647C, (int) 0.0, new double[][]{{24.0, 150.0, 1.6}, {240.0, 142.0, 1.5}});
        Art.ground(g, (int) 0xFF8892A8, 192.0, 3.0, 0.0);
        Art.ground(g, (int) 0xFFAAB3C6, 200.0, 1.0, 2.0);
        { double[][] a40 = {{40.0, 206.0, 14.0}, {220.0, 204.0, 18.0}}; for (int n41 = 0; n41 < a40.length; n41++) { double x = a40[n41][0]; double y = a40[n41][1]; double r = a40[n41][2]; Art.r(g, (int) 0xFF6F788E, (x - r), y, (r * 2.0), 5.0); Art.r(g, (int) 0xFFD5DCEA, (x - r), (y + 5.0), (r * 2.0), 1.0); } }
    }

    private static void bg18(Px g, double t, K k) {
        Art.r(g, (int) 0xFF0E0716, 0.0, 0.0, 400.0, 225.0);
        for (double i = 0.0; (i < 90.0); i++) Art.r(g, (int) (((i % 3.0) != 0) ? 0xFF4A3060 : 0xFF8A62A8), (Art.rnd(i) * 400.0), (Art.rnd((i + 60.0)) * 170.0), (1.0 + (i % 2.0)), 1.0);
        { double[][] a41 = {{4.0, 60.0, 22.0}, {34.0, 104.0, 18.0}, {218.0, 92.0, 20.0}, {246.0, 46.0, 26.0}}; for (int n42 = 0; n42 < a41.length; n42++) { double x = a41[n42][0]; double y = a41[n42][1]; double w = a41[n42][2]; Art.r(g, (int) 0xFF1E142C, x, y, w, 150.0); Art.r(g, (int) 0xFF33244A, x, y, w, 3.0); Art.r(g, (int) 0xFFFF9AF0, ((x + (w / 2.0)) - 3.0), ((y - 11.0) + (Math.sin(((t * 2.0) + x)) * 2.0)), 6.0, 6.0); } }
        for (double i = 0.0; (i < 40.0); i++) { double w = (((8.0 + (Math.sin(((t * 2.0) + (i * 0.4))) * 5.0)) * Math.sin(((i / 40.0) * Math.PI))) * 3.4); g.alpha = 0.35; Art.r(g, (int) (k.a((-0.2))), (137.0 - w), (8.0 + (i * 4.0)), (w * 2.0), 4.0); g.alpha = 1.0; }
        Art.ground(g, (int) 0xFFB9B87C, 194.0, 3.0, 0.0);
        Art.ground(g, (int) 0xFF9A9A62, 206.0, 1.0, 0.0);
    }

    private static void bg19(Px g, double t, K k) {
        Art.r(g, (int) 0xFF1E0A08, 0.0, 0.0, 400.0, 225.0);
        for (double i = 0.0; (i < 40.0); i++) Art.r(g, (int) 0xFF30110C, (i * 10.0), 0.0, 10.0, (6.0 + (Art.rnd(i) * 20.0)));
        Art.tri(g, (int) 0xFF3F1A14, 137.0, 52.0, 150.0, 1.0);
        Art.r(g, (int) 0xFFFF8A2A, 118.0, 58.0, 39.0, 7.0);
        for (double i = 0.0; (i < 22.0); i++) { double q = (((t * 0.6) + Art.rnd(i)) % 1.0); Art.r(g, (int) ((q < 0.5) ? 0xFFFFE07A : 0xFFFF6A1A), (137.0 + (((Art.rnd((i + 5.0)) - 0.5) * 190.0) * q)), ((58.0 - (q * 90.0)) + ((q * q) * 120.0)), 4.0, 4.0); }
        { double[][] a42 = {{96.0, 100.0}, {176.0, 104.0}, {150.0, 64.0}, {118.0, 66.0}}; for (int n43 = 0; n43 < a42.length; n43++) { double x = a42[n43][0]; double y = a42[n43][1]; Art.r(g, (int) 0xFFFF6A1A, x, y, 4.0, 96.0); } }
        Art.ground(g, (int) 0xFFC93C0C, 196.0, 2.0, (t * 0.4));
        for (double i = 0.0; (i < 16.0); i++) Art.r(g, (int) 0xFFFFC04A, ((((i * 29.0) + (t * 8.0)) % 420.0) - 10.0), (201.0 + ((i % 4.0) * 6.0)), 12.0, 1.0);
    }

    private static void prop4(Px g, double t, K k) {
        for (double y = 40.0; (y < 200.0); y += 2.0) { double w = (((y - 34.0) * 0.86) + (Math.sin((y * 0.5)) * 2.0)); Art.r(g, (int) ((y < (66.0 + (Math.sin(y) * 4.0))) ? k.a(0.05) : k.a(((-0.55) - (((y % 16.0) < 2.0) ? 0.06 : 0.0)))), (138.0 - w), y, (w * 2.0), 2.0); }
    }

    private static void prop5(Px g, double t, K k) {
        g.alpha = 0.55;
        for (double i = 0.0; (i < 6.0); i++) { double a = (((i * Math.PI) / 3.0) + (Math.PI / 2.0)); for (double r = 14.0; (r < 92.0); r += 2.0) Art.r(g, (int) 0xFFBFE6FF, (138.0 + (Math.cos(a) * r)), (108.0 + ((Math.sin(a) * r) * 0.86)), 2.0, 2.0); { double[] a43 = {34.0, 58.0, 78.0}; for (int n44 = 0; n44 < a43.length; n44++) { double r = a43[n44]; { double[] a44 = {(-1.0), 1.0}; for (int n45 = 0; n45 < a44.length; n45++) { double s = a44[n45]; for (double j = 0.0; (j < 14.0); j += 2.0) Art.r(g, (int) 0xFFE8F9FF, ((138.0 + (Math.cos(a) * r)) + (Math.cos((a + s)) * j)), (108.0 + (((Math.sin(a) * r) + (Math.sin((a + s)) * j)) * 0.86)), 2.0, 2.0); } } } } }
        g.alpha = 1.0;
    }

    private static void prop9(Px g, double t, K k) {
        g.alpha = 0.35;
        for (double y = 54.0; (y < 110.0); y += 2.0) { double w = ((y - 50.0) * 1.13); Art.r(g, (int) 0xFF5A3018, (138.0 - w), y, (w * 2.0), 2.0); }
        Art.r(g, (int) 0xFF6D4A2B, 72.0, 110.0, 134.0, 70.0);
        g.alpha = 1.0;
        Art.r(g, (int) 0xFF3B2412, 70.0, 177.0, 136.0, 7.0);
        Art.r(g, (int) 0xFF8A6238, 70.0, 178.0, 136.0, 2.0);
        Art.r(g, (int) 0xFF3B2412, 70.0, 107.0, 136.0, 5.0);
        Art.r(g, (int) 0xFF1C1008, 126.0, 142.0, 24.0, 36.0);
        Art.r(g, (int) 0xFF7A4A24, 128.0, 144.0, 20.0, 34.0);
        Art.r(g, (int) 0xFFFFE08A, 143.0, 160.0, 2.0, 3.0);
    }

    private static void prop12(Px g, double t, K k) {
        double b = (Math.sin((t * 1.3)) * 2.0);
        { double[][] a45 = {{44.0, 78.0, 34.0}, {92.0, 126.0, 44.0}}; for (int n46 = 0; n46 < a45.length; n46++) { double y0 = a45[n46][0]; double y1 = a45[n46][1]; double w = a45[n46][2]; for (double y = y0; (y < y1); y += 2.0) { double q = (Math.sin((((y - y0) / (y1 - y0)) * Math.PI)) * (6.0 + b)); Art.r(g, (int) (((y % 12.0) < 2.0) ? 0xFFC9D8EA : 0xFFEEF5FF), ((138.0 - w) - (q * 0.4)), y, ((w * 2.0) + q), 2.0); } } }
        for (double y = 164.0; (y < 198.0); y += 2.0) { double w = (82.0 - ((y - 164.0) * 1.1)); Art.r(g, (int) (((y % 8.0) < 2.0) ? 0xFF4A321C : 0xFF6B4A2A), (138.0 - w), y, (w * 2.0), 2.0); }
        Art.r(g, (int) 0xFFE0564A, 138.0, 18.0, (16.0 + b), 7.0);
        { double[][] a46 = Art.curve(new double[]{62.0, 164.0}, new double[]{138.0, 88.0}, 6.0); for (int n47 = 0; n47 < a46.length; n47++) { double i = n47; double x = a46[n47][0]; double y = a46[n47][1]; if (((i % 3.0) != 0)) Art.r(g, (int) 0xFF2C1C10, x, y, 1.0, 1.0); } }
        { double[][] a47 = Art.curve(new double[]{214.0, 164.0}, new double[]{138.0, 88.0}, 6.0); for (int n48 = 0; n48 < a47.length; n48++) { double i = n48; double x = a47[n48][0]; double y = a47[n48][1]; if (((i % 3.0) != 0)) Art.r(g, (int) 0xFF2C1C10, x, y, 1.0, 1.0); } }
    }

    private static void prop13(Px g, double t, K k) {
        double f = (Math.sin((t * 1.6)) * 2.0);
        { double[] a48 = {(-1.0), 1.0}; for (int n49 = 0; n49 < a48.length; n49++) { double s = a48[n49]; for (double i = 0.0; (i < 9.0); i++) { double x = (138.0 + (s * (18.0 + (i * 11.0)))); double y = ((104.0 - (Math.sin(((i / 8.0) * 2.4)) * 36.0)) + 10.0); double h = (26.0 + (Math.sin(((i / 8.0) * 3.0)) * 34.0)); for (double j = 0.0; (j < h); j += 2.0) Art.r(g, (int) ((j > (h - 6.0)) ? 0xFF7A5526 : (((i % 2.0) != 0) ? 0xFFC79A4C : 0xFFB0853C)), ((x + ((s * j) * 0.22)) - 5.0), ((y + j) + ((f * i) / 8.0)), (10.0 - ((j / h) * 4.0)), 2.0); } } }
    }

    private static void prop10(Px g, double t, K k) {
        Art.r(g, (int) 0xFF0D0A08, 52.0, 42.0, 172.0, 40.0);
        Art.r(g, (int) 0xFF4F545C, 54.0, 44.0, 168.0, 36.0);
        Art.r(g, (int) 0xFF6B7078, 54.0, 44.0, 168.0, 5.0);
        Art.r(g, (int) 0xFF33373D, 54.0, 74.0, 168.0, 6.0);
        { double[] a49 = {62.0, 212.0}; for (int n50 = 0; n50 < a49.length; n50++) { double x = a49[n50]; Art.r(g, (int) 0xFFA9B0BA, x, 58.0, 4.0, 4.0); } }
    }

    private static void prop17(Px g, double t, K k) {
        for (double y = (-92.0); (y <= 92.0); y += 2.0) { double a = Math.sqrt(((92.0 * 92.0) - (y * y))); double q = ((74.0 * 74.0) - (y * y)); double x0 = (168.0 - a); double x1 = ((q > 0.0) ? (194.0 - Math.sqrt(q)) : (168.0 + (a * 0.3))); if (((x1 > x0) && ((110.0 + y) > 6.0))) Art.r(g, (int) 0xFF4A5876, x0, (110.0 + y), (x1 - x0), 2.0); }
        { double[][] a50 = {{92.0, 90.0, 6.0}, {96.0, 146.0, 8.0}, {132.0, 178.0, 5.0}}; for (int n51 = 0; n51 < a50.length; n51++) { double x = a50[n51][0]; double y = a50[n51][1]; double r = a50[n51][2]; Art.disc(g, (int) 0xFF3D4963, x, y, r); } }
    }

    private static void prop18(Px g, double t, K k) {
        for (double y = (-66.0); (y <= 66.0); y += 2.0) { double w = ((Math.sqrt((1.0 - Math.pow((y / 66.0), 2.0))) * 98.0) * (1.0 - (Math.abs(y) / 160.0))); g.alpha = 0.5; Art.r(g, (int) (k.a((-0.72))), (138.0 - w), (112.0 + y), (w * 2.0), 2.0); }
        g.alpha = 1.0;
        Art.disc(g, (int) (k.a((-0.55))), 138.0, 98.0, 30.0);
        Art.disc(g, (int) 0xFF0A0412, 138.0, 98.0, 21.0);
    }

    private static void prop15(Px g, double t, K k) {
        Art.disc(g, (int) (k.a((-0.5))), 138.0, 110.0, 34.0);
        Art.disc(g, (int) 0xFF0C0818, 138.0, 110.0, 28.0);
        for (double i = 0.0; (i < 40.0); i++) { double a = ((i * 0.157) + (t * 0.5)); double r = (33.0 + (i % 4.0)); Art.r(g, (int) (((i % 3.0) != 0) ? k.a(0.2) : k.a(0.7)), (138.0 + (Math.cos(a) * r)), (110.0 + (Math.sin(a) * r)), 2.0, 2.0); }
    }

    private static void prop11(Px g, double t, K k) {
        { double[][] a51 = {{60.0, 192.0}, {190.0, 192.0}}; for (int n52 = 0; n52 < a51.length; n52++) { double x = a51[n52][0]; double y = a51[n52][1]; Art.r(g, (int) 0xFF3A2A20, x, y, 6.0, 14.0); } }
    }

    static final Paint[] SCENES = {Scenes::scenes0, Scenes::scenes1, Scenes::scenes2, Scenes::scenes3, Scenes::scenes4, Scenes::scenes5, Scenes::scenes6, Scenes::scenes7, Scenes::scenes8, Scenes::scenes9, Scenes::scenes10, Scenes::scenes11, Scenes::scenes12, Scenes::scenes13, Scenes::scenes14, Scenes::scenes15, Scenes::scenes16, Scenes::scenes17, Scenes::scenes18, Scenes::scenes19};

    static final Paint[] BG = {Scenes::bg0, Scenes::bg1, Scenes::bg2, Scenes::bg3, Scenes::bg4, Scenes::bg5, Scenes::bg6, Scenes::bg7, Scenes::bg8, Scenes::bg9, Scenes::bg10, Scenes::bg11, Scenes::bg12, Scenes::bg13, Scenes::bg14, Scenes::bg15, Scenes::bg16, Scenes::bg17, Scenes::bg18, Scenes::bg19};

    static final Paint[] PROP = {null, null, null, null, Scenes::prop4, Scenes::prop5, null, null, null, Scenes::prop9, Scenes::prop10, Scenes::prop11, Scenes::prop12, Scenes::prop13, null, Scenes::prop15, null, Scenes::prop17, Scenes::prop18, null};

    private Scenes() {}
}
