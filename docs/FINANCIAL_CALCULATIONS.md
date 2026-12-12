# Financial calculations

All monetary values use Java BigDecimal and DECIMAL(12,2). Amount input is positive, has at most ten integral digits and at most two fractional digits. INR display groups the final three integral digits and preceding pairs of digits, for example ₹12,34,567.89.

| Measure | Formula |
| --- | --- |
| Net balance | Income minus expenses |
| Savings rate | Net balance divided by positive income, multiplied by 100 |
| Budget remaining | Category limit minus actual category expenses |
| Budget utilization | Category expenses divided by category limit, multiplied by 100 |
| Budget exceeded amount | Absolute negative remainder, otherwise zero |
| Balance month-over-month change | Current balance minus previous balance, divided by positive previous balance, multiplied by 100 |

Percentages round to two decimal places with HALF_UP. Zero income and nonpositive previous balance produce N/A for the relevant ratio. Negative net balances are supported.

A monthly report uses the first day at 00:00 inclusive through the first day of the next month exclusive. Full calendar-month comparisons use the complete previous calendar month, including its final days. Custom-range comparisons shift both calendar endpoints back one month with normal Java date clamping. Date filters include the final day through its last DATETIME(6) microsecond.

Budget states are On track below 80%, Approaching limit from 80% through 100%, and Over budget above 100%. Progress bars cap visually at 100% while the textual percentage and exceeded amount show the actual values.

Totals, category projections and transaction counts are aggregate database queries scoped to the authenticated client. Recent entries use bounded queries. Charts encode database results, with the numeric values available as text.

Monthly recurring dates preserve an end-of-month schedule, such as January 31 → February 28/29 → March 31. Yearly occurrences use the same calendar clamping. Due-date row locks and a unique template/due-date occurrence constraint protect repeated and concurrent applications.
