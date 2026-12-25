package com.somannth.pae.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Formatting helpers for Indian currency notation and timestamps.
 */
public final class FormatUtils {

    private FormatUtils() {
    }

    /**
     * Formats numbers using Indian digit grouping (e.g. 1,23,456.78) with up to 2 decimal places.
     */
    public static String formatInr(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return "0";
        }
        boolean negative = value < 0;
        double abs = Math.abs(value);
        DecimalFormat df = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.US));
        String raw = df.format(abs);
        String[] parts = raw.split("\\.");
        String intPart = parts[0];
        String grouped = groupIndian(intPart);
        String result = parts.length > 1 ? grouped + "." + parts[1] : grouped;
        return negative ? "-" + result : result;
    }

    public static String formatInrString(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "0";
        }
        try {
            return formatInr(Double.parseDouble(value.trim()));
        } catch (NumberFormatException e) {
            return value.trim();
        }
    }

    public static String formatPlainNumber(double value) {
        DecimalFormat df = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.US));
        return df.format(value);
    }

    public static String formatDateTime(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    private static String groupIndian(String digits) {
        int len = digits.length();
        if (len <= 3) {
            return digits;
        }
        String lastThree = digits.substring(len - 3);
        String rest = digits.substring(0, len - 3);
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (int i = rest.length() - 1; i >= 0; i--) {
            sb.append(rest.charAt(i));
            count++;
            if (count == 2 && i > 0) {
                sb.append(',');
                count = 0;
            }
        }
        sb.reverse().append(',').append(lastThree);
        return sb.toString();
    }
}
