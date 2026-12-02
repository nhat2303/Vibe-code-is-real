package com.quanan.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

/** Định dạng tiền VNĐ: 45.000đ */
public final class MoneyUtil {
    private static final DecimalFormat DF;

    static {
        DecimalFormatSymbols s = new DecimalFormatSymbols();
        s.setGroupingSeparator('.');
        DF = new DecimalFormat("#,##0", s);
    }

    private MoneyUtil() {
    }

    public static synchronized String format(long value) {
        return DF.format(value) + "đ";
    }

    /** Đọc số tiền từ chuỗi người dùng nhập ("45.000", "45000đ"...). Ném NumberFormatException nếu không hợp lệ. */
    public static long parse(String text) {
        String digits = text == null ? "" : text.replaceAll("[^0-9]", "");
        if (digits.isEmpty() || digits.length() > 15) {
            throw new NumberFormatException("Giá không hợp lệ");
        }
        return Long.parseLong(digits);
    }
}
