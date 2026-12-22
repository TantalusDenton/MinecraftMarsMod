package com.tantalus.biomod.cell;

import java.util.Map;
import java.util.TreeMap;

/** Minimal chemical formula reader, used to prove that every reaction conserves atoms and charge. */
public final class Formula {
    private Formula() {}

    /** Atom counts of one species such as C6H12O6 or Fe^2+. Net charge is stored under "charge". */
    public static Map<String, Integer> atoms(String species) {
        Map<String, Integer> out = new TreeMap<>();
        String body = species;
        int caret = species.indexOf('^');
        if (caret >= 0) {
            body = species.substring(0, caret);
            String charge = species.substring(caret + 1);
            int sign = charge.endsWith("-") ? -1 : 1;
            String digits = charge.replaceAll("[^0-9]", "");
            out.put("charge", sign * (digits.isEmpty() ? 1 : Integer.parseInt(digits)));
        }
        int i = 0;
        while (i < body.length()) {
            if (!Character.isUpperCase(body.charAt(i))) throw new IllegalArgumentException("Bad formula " + species);
            int end = i + 1;
            while (end < body.length() && Character.isLowerCase(body.charAt(end))) end++;
            String element = body.substring(i, end);
            i = end;
            while (end < body.length() && Character.isDigit(body.charAt(end))) end++;
            out.merge(element, end == i ? 1 : Integer.parseInt(body.substring(i, end)), Integer::sum);
            i = end;
        }
        return out;
    }

    /** Atom counts of one side of an equation, for example "6 CO2 + 6 H2O". */
    public static Map<String, Integer> side(String text) {
        Map<String, Integer> total = new TreeMap<>();
        for (String raw : text.trim().split(" \\+ ")) {
            String[] parts = raw.trim().split(" ");
            int n = parts.length == 2 ? Integer.parseInt(parts[0]) : 1;
            atoms(parts[parts.length - 1]).forEach((k, v) -> total.merge(k, n * v, Integer::sum));
        }
        total.values().removeIf(v -> v == 0);
        return total;
    }

    /** The same text with real subscripts, superscripts and arrows, for display. */
    public static String pretty(String text) {
        StringBuilder out = new StringBuilder();
        boolean raised = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            char before = i == 0 ? ' ' : text.charAt(i - 1);
            if (c == '^') raised = true;
            else if (raised && Character.isDigit(c)) out.append("\u2070\u00b9\u00b2\u00b3\u2074\u2075\u2076\u2077\u2078\u2079".charAt(c - '0'));
            else if (raised && (c == '+' || c == '-')) { out.append(c == '+' ? '\u207a' : '\u207b'); raised = false; }
            else if (Character.isDigit(c) && out.length() > 0 && (Character.isLetter(before) || Character.isDigit(before) && isSubscript(out.charAt(out.length() - 1))))
                out.append((char) ('\u2080' + c - '0'));
            else out.append(c);
        }
        return out.toString().replace("->", "\u2192");
    }

    private static boolean isSubscript(char c) { return c >= '\u2080' && c <= '\u2089'; }

    public static boolean balanced(String equation) {
        String[] sides = equation.split(" -> ");
        return sides.length == 2 && side(sides[0]).equals(side(sides[1]));
    }
}
