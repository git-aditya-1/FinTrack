package com.fintrack.service;

import com.fintrack.dto.TransactionFilter;
import com.fintrack.entity.*;
import java.nio.charset.StandardCharsets;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CsvExportService {
    private final IncomeService income;
    private final ExpenseService expenses;

    public CsvExportService(IncomeService income, ExpenseService expenses) {
        this.income = income;
        this.expenses = expenses;
    }

    @Transactional(readOnly = true)
    public byte[] export(Long owner, TransactionType type, TransactionFilter range) {
        StringBuilder output = new StringBuilder("Date,Category,Amount,Description\r\n");
        int index = 0;
        Page<? extends FinancialTransaction> page;
        do {
            var filter = new TransactionFilter(range.categoryId(), range.start(), range.end(), range.minAmount(),
                    range.maxAmount(), index++, 100, range.sort(),range.search(),range.direction());
            page = type == TransactionType.INCOME ? income.filter(owner, filter) : expenses.filter(owner, filter);
            for (FinancialTransaction row : page) {
                output.append(csv(row.getDateTime().toString())).append(',').append(csv(row.getCategory().getName()))
                        .append(',').append(row.getAmount().toPlainString()).append(',').append(csv(row.getDescription()))
                        .append("\r\n");
            }
        } while (page.hasNext());
        return output.toString().getBytes(StandardCharsets.UTF_8);
    }

    static String csv(String value) {
        if (value == null) return "";
        String trimmed = value.stripLeading();
        if ((!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0) || value.startsWith("\t") || value.startsWith("\r") || value.startsWith("\n"))
            value = "'" + value;
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
