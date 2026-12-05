class Base64Decoder {
    private static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";

    static byte[] decode(String s) {
        String clean = s.replaceAll("[\\s\\r\\n]", "").replaceAll("=+$", "");
        int len = clean.length();
        int outLen = len * 3 / 4;
        byte[] out = new byte[outLen];
        int oi = 0;
        for (int i = 0; i < len; i += 4) {
            int c0 = val(clean.charAt(i));
            int c1 = i + 1 < len ? val(clean.charAt(i + 1)) : 0;
            int c2 = i + 2 < len ? val(clean.charAt(i + 2)) : 0;
            int c3 = i + 3 < len ? val(clean.charAt(i + 3)) : 0;
            int n = (c0 << 18) | (c1 << 12) | (c2 << 6) | c3;
            if (oi < outLen) out[oi++] = (byte) (n >> 16);
            if (oi < outLen) out[oi++] = (byte) (n >> 8);
            if (oi < outLen) out[oi++] = (byte) n;
        }
        return out;
    }

    static int val(char c) {
        if (c == '=') return 0;
        int v = CHARS.indexOf(c);
        if (v < 0) throw new IllegalArgumentException("Invalid base64 character: " + c);
        return v;
    }
}
