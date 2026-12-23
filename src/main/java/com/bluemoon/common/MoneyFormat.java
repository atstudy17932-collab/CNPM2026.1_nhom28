package com.bluemoon.common;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Dùng trong Thymeleaf: ${@fmt.money(x)} */
@Component("fmt")
public class MoneyFormat {
    public String money(Object value) {
        if (value == null) return "";
        BigDecimal b = value instanceof BigDecimal bd ? bd : new BigDecimal(value.toString());
        DecimalFormat df = new DecimalFormat("#,##0.###", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("vi-VN")));
        return df.format(b) + " đ";
    }
}
