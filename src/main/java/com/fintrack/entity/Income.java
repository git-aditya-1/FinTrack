package com.fintrack.entity;
import jakarta.persistence.*; import java.math.BigDecimal; import java.time.LocalDateTime;
@Entity @Table(name="incomes") public class Income extends FinancialTransaction { protected Income(){} public Income(Client c,Category cat,BigDecimal a,LocalDateTime dt,String d){super(c,cat,a,dt,d);} }
