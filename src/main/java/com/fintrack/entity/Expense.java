package com.fintrack.entity;
import jakarta.persistence.*; import java.math.BigDecimal; import java.time.LocalDateTime;
@Entity @Table(name="expenses") public class Expense extends FinancialTransaction { protected Expense(){} public Expense(Client c,Category cat,BigDecimal a,LocalDateTime dt,String d){super(c,cat,a,dt,d);} }
