package com.fintrack.util;

import java.math.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

@Component("display")
public class Display {
    public String money(BigDecimal amount) {
        String value = amount.abs().setScale(2,RoundingMode.HALF_UP).toPlainString();
        int dot=value.indexOf('.');
        String digits=value.substring(0,dot);
        String result=digits.length()<=3 ? digits : digits.substring(digits.length()-3);
        for(int end=digits.length()-3;end>0;end-=2) {
            result=digits.substring(Math.max(0,end-2),end)+","+result;
        }
        return (amount.signum()<0 ? "−" : "")+"₹"+result+value.substring(dot);
    }
    public String percent(BigDecimal value) {return value==null ? "N/A" : value.setScale(2,RoundingMode.HALF_UP)+"%";}
    public String date(LocalDateTime value) {return value.format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"));}
}
