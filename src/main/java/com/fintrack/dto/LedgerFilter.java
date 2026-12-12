package com.fintrack.dto;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.data.domain.Sort;
public record LedgerFilter(LocalDate start,LocalDate end,Long categoryId,BigDecimal minAmount,
        BigDecimal maxAmount,Integer page,String sort,String search,Sort.Direction direction) {
    public TransactionFilter query() {
        return new TransactionFilter(categoryId,start==null?null:start.atStartOfDay(),
                end==null?null:end.atTime(23,59,59,999999000),minAmount,maxAmount,
                page==null?0:page,10,sort,search,direction);
    }
}
