package de.handymod;

import java.math.BigDecimal;
import java.math.MathContext;

/** Rechnet Ausdruecke wie 2+3*(4-1) mit Punkt-vor-Strich. */
public final class Calc {
    private final String s;
    private int i = 0, depth = 0;

    private Calc(String s) { this.s = s; }

    public static String eval(String text) {
        try {
            Calc c = new Calc(text.replace(" ", "").replace(',', '.'));
            BigDecimal v = c.sum();
            if (c.i != c.s.length()) return "Fehler";
            return v.round(new MathContext(12)).stripTrailingZeros().toPlainString().replace('.', ',');
        } catch (RuntimeException e) {
            return "Fehler";
        }
    }

    private boolean eat(char ch) {
        if (i < s.length() && s.charAt(i) == ch) { i++; return true; }
        return false;
    }

    private BigDecimal sum() {
        BigDecimal v = product();
        while (true) {
            if (eat('+')) v = v.add(product());
            else if (eat('-')) v = v.subtract(product());
            else return v;
        }
    }

    private BigDecimal product() {
        BigDecimal v = value();
        while (true) {
            if (eat('*')) v = v.multiply(value(), MathContext.DECIMAL64);
            else if (eat('/')) v = v.divide(value(), MathContext.DECIMAL64);
            else return v;
        }
    }

    private BigDecimal value() {
        if (++depth > 100) throw new IllegalStateException();
        BigDecimal v;
        if (eat('-')) v = value().negate();
        else if (eat('(')) {
            v = sum();
            if (!eat(')')) throw new IllegalStateException();
        } else {
            int start = i;
            while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) i++;
            v = new BigDecimal(s.substring(start, i));
        }
        depth--;
        return v;
    }
}
