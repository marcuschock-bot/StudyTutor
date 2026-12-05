class Base64Encoder {
    private static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";

    static String encode(byte[] in) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < in.length; i += 3) {
            int b0 = in[i] & 0xFF;
            int b1 = i + 1 < in.length ? in[i + 1] & 0xFF : 0;
            int b2 = i + 2 < in.length ? in[i + 2] & 0xFF : 0;
            int n = (b0 << 16) | (b1 << 8) | b2;
            sb.append(CHARS.charAt(n >> 18 & 63));
            sb.append(CHARS.charAt(n >> 12 & 63));
            sb.append(i + 1 < in.length ? CHARS.charAt(n >> 6 & 63) : '=');
            sb.append(i + 2 < in.length ? CHARS.charAt(n & 63) : '=');
        }
        return sb.toString();
    }
}
