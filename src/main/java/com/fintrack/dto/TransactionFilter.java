package com.fintrack.dto;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.data.domain.Sort;
public record TransactionFilter(Long categoryId,LocalDateTime start,LocalDateTime end,BigDecimal minAmount,
        BigDecimal maxAmount,int page,int size,String sort,String search,Sort.Direction direction) {
    public TransactionFilter(Long categoryId,LocalDateTime start,LocalDateTime end,BigDecimal minAmount,
            BigDecimal maxAmount,int page,int size,String sort) {
        this(categoryId,start,end,minAmount,maxAmount,page,size,sort,"",Sort.Direction.DESC);
    }
    public TransactionFilter {
        if(start==null)start=LocalDateTime.of(2000,1,1,0,0);
        if(end==null)end=LocalDateTime.of(2101,1,1,0,0);
        if(minAmount==null)minAmount=BigDecimal.ZERO;
        if(maxAmount==null)maxAmount=new BigDecimal("9999999999.99");
        if(page<0)page=0;
        if(size<1||size>100)size=10;
        if(sort==null||!sort.matches("dateTime|amount|createdAt"))sort="dateTime";
        if(search==null)search="";
        if(search.length()>100)throw new IllegalArgumentException("Search is too long");
        if(direction==null)direction=Sort.Direction.DESC;
        if(start.isAfter(end)||minAmount.signum()<0||minAmount.compareTo(maxAmount)>0)
            throw new IllegalArgumentException("Check the date and amount ranges");
    }
}
