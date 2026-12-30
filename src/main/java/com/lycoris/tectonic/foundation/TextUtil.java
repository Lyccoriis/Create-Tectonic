package com.lycoris.tectonic.foundation;

public final class TextUtil {
    private TextUtil() {
    }

    public static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        StringBuilder sb = new StringBuilder();
        for (String w : s.split(" "))
            if (!w.isEmpty()) sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(" ");
        return sb.toString().trim();
    }

    public static String prettyId(String namespacedId) {
        String local = namespacedId.contains(":") ? namespacedId.split(":")[1] : namespacedId;
        return capitalize(local.replace("_", " "));
    }
}
