$ErrorActionPreference = 'Stop'
$base = 'http://127.0.0.1:8080'
function Check($condition, $message) { if (!$condition) { throw $message } }
function Get-Page($session, $path) {
    return Invoke-WebRequest -UseBasicParsing -WebSession $session -Uri ($base + $path)
}
function Token($page) {
    $value = [regex]::Match($page.Content, 'name="_csrf"\s+value="([^"]+)"').Groups[1].Value
    Check ($value.Length -gt 0) 'CSRF token absent'
    return $value
}
function Submit($session, $path, $values, $source='/dashboard') {
    $values['_csrf'] = Token (Get-Page $session $source)
    return Invoke-WebRequest -UseBasicParsing -WebSession $session -Uri ($base+$path) -Method Post -Body $values
}
function Expect-Status($action, $expected) {
    try { $response = & $action; $actual=[int]$response.StatusCode }
    catch { $actual=[int]$_.Exception.Response.StatusCode }
    Check ($actual -eq $expected) ("Expected HTTP "+$expected+", received "+$actual)
}
function Login($session, $name, $password) {
    $response = Submit $session '/login' @{username=$name;password=$password} '/login'
    Check ($response.Content.Contains('Financial overview')) 'Login failed'
}
Check ((Invoke-RestMethod "$base/actuator/health").status -eq 'UP') 'Health failed'
$suffix = [guid]::NewGuid().ToString('N').Substring(0,10)
$name = 'qa.'+$suffix
$otherName = 'qa.other.'+$suffix
$password = [guid]::NewGuid().ToString('N')
$newPassword = [guid]::NewGuid().ToString('N')
$session = New-Object Microsoft.PowerShell.Commands.WebRequestSession
$other = New-Object Microsoft.PowerShell.Commands.WebRequestSession
foreach ($pair in @(@($session,$name),@($other,$otherName))) {
    $registration = Submit $pair[0] '/register' @{firstName='Synthetic';lastName='Verification';email=($pair[1]+'@example.invalid');username=$pair[1];password=$password;confirmPassword=$password} '/register'
    Check ($registration.Content.Contains('Sign in to FinTrack')) 'Registration failed'
    Login $pair[0] $pair[1] $password
}
foreach ($path in '/','/dashboard','/transactions/EXPENSE','/transactions/INCOME','/transactions/EXPENSE/new','/transactions/INCOME/new','/categories','/budgets','/recurring','/reports','/account') {
    Check ((Get-Page $session $path).StatusCode -eq 200) ("Page failed "+$path)
}
$categories = Get-Page $session '/recurring'
$expenseId = [regex]::Match($categories.Content,'value="(\d+)" data-type="EXPENSE"').Groups[1].Value
$incomeId = [regex]::Match($categories.Content,'value="(\d+)" data-type="INCOME"').Groups[1].Value
Check ($expenseId -and $incomeId) 'Category options absent'
$at = (Get-Date).AddDays(-1).ToString('yyyy-MM-ddTHH:mm')
foreach ($type in 'EXPENSE','INCOME') {
    $cat = if ($type -eq 'EXPENSE') {$expenseId} else {$incomeId}
    $path='/transactions/'+$type
    Submit $session $path @{categoryId=$cat;amount='1234.56';dateTime=$at;description='QA entry, "quoted"'} | Out-Null
    $list=Get-Page $session $path
    $id=[regex]::Match($list.Content,('/transactions/'+$type+'/(\d+)/edit')).Groups[1].Value
    Check ($id.Length -gt 0) 'Created row absent'
    Expect-Status { Get-Page $other ($path+'/'+$id) } 404
    Expect-Status { Submit $other ($path+'/'+$id+'/delete') @{} } 404
    Submit $session ($path+'/'+$id) @{categoryId=$cat;amount='1543.21';dateTime=$at;description="QA edited"} | Out-Null
    $csv=Get-Page $session ($path+'/export?search=QA')
    Check ($csv.Headers['Content-Type'].Contains('text/csv')) 'CSV headers failed'
    Check ($csv.Content.Contains('1543.21')) 'Edited amount absent in CSV'
    Check (!(Get-Page $other ($path+'/export')).Content.Contains('1543.21')) 'CSV leaked another account'
    Submit $session ($path+'/'+$id+'/delete') @{} | Out-Null
    Check (!(Get-Page $session ($path+'/export')).Content.Contains('1543.21')) 'Deletion failed'
}
$invalid=Submit $session '/transactions/EXPENSE' @{categoryId=$expenseId;amount='0';dateTime=$at}
Check ($invalid.Content.Contains('Check these fields')) 'Inline validation absent'
Expect-Status { Invoke-WebRequest -UseBasicParsing -WebSession $session -Uri "$base/categories" -Method Post -Body @{name='No token';transactionType='EXPENSE'} } 403
Submit $session '/categories' @{name='QA private category';transactionType='EXPENSE'} | Out-Null
$custom=Get-Page $session '/categories'
$customId=[regex]::Match($custom.Content,'/categories/(\d+)/rename').Groups[1].Value
Expect-Status { Submit $other ("/categories/$customId/archive") @{} } 403
Submit $session ("/categories/$customId/rename") @{name='QA renamed';transactionType='EXPENSE'} | Out-Null
Submit $session ("/categories/$customId/archive") @{} | Out-Null
Submit $session ("/categories/$customId/activate") @{} | Out-Null
$month=(Get-Date).Month
$year=(Get-Date).Year
Submit $session '/budgets' @{categoryId=$expenseId;month=$month;year=$year;limitAmount='500'} | Out-Null
$budget=Get-Page $session '/budgets'
$budgetId=[regex]::Match($budget.Content,'/budgets/(\d+)/delete').Groups[1].Value
Check ($budgetId.Length -gt 0) 'Budget absent'
Expect-Status { Submit $other ("/budgets/$budgetId/delete") @{} } 404
Submit $session '/budgets' @{categoryId=$expenseId;month=$month;year=$year;limitAmount='600'} | Out-Null
Check ((Get-Page $session '/budgets').Content.Contains('600.00')) 'Budget edit failed'
Submit $session ("/budgets/$budgetId/delete") @{} | Out-Null
$due=(Get-Date).AddDays(-1).ToString('yyyy-MM-dd')
Submit $session '/recurring' @{categoryId=$incomeId;transactionType='INCOME';amount='250';description='QA recurring';frequency='MONTHLY';nextDueDate=$due} | Out-Null
$templates=Get-Page $session '/recurring'
$templateId=[regex]::Match($templates.Content,'/recurring/(\d+)/edit').Groups[1].Value
Get-Page $session ("/recurring/$templateId/edit") | Out-Null
Submit $session ("/recurring/$templateId") @{categoryId=$incomeId;transactionType='INCOME';amount='300';description='QA edited template';frequency='MONTHLY';nextDueDate=$due} | Out-Null
Expect-Status { Submit $other ("/recurring/$templateId/apply") @{due=$due} } 404
Submit $session ("/recurring/$templateId/apply") @{due=$due} | Out-Null
Expect-Status { Submit $session ("/recurring/$templateId/apply") @{due=$due} } 409
Submit $session ("/recurring/$templateId/archive") @{} | Out-Null
Submit $session ("/recurring/$templateId/activate") @{} | Out-Null
Submit $session ("/recurring/$templateId/archive") @{} | Out-Null
Submit $session '/account' @{firstName='Synthetic Updated';lastName='Verification';email=($name+'@example.invalid')} | Out-Null
Check ((Get-Page $session '/account').Content.Contains('Synthetic Updated')) 'Profile edit failed'
Submit $session '/account/password' @{currentPassword=$password;newPassword=$newPassword;confirmPassword=$newPassword} | Out-Null
Submit $session '/logout' @{} | Out-Null
Login $session $name $newPassword
Submit $session '/logout' @{} | Out-Null
foreach ($demo in 'demo.asha','demo.dev') {
    $s=New-Object Microsoft.PowerShell.Commands.WebRequestSession
    Login $s $demo ($demo+'-local')
    $expenses=@((Get-Page $s '/transactions/EXPENSE/export').Content | ConvertFrom-Csv)
    $incomes=@((Get-Page $s '/transactions/INCOME/export').Content | ConvertFrom-Csv)
    Check ($expenses.Count -eq 40 -and $incomes.Count -eq 10) 'Demo fixture counts differ'
    Check ((Get-Page $s '/transactions/EXPENSE?page=1&sort=amount&direction=ASC').Content.Contains('page 2 of 4')) 'Pagination or sorting failed'
    foreach ($offset in 0,1,2) {
        $period=(Get-Date).AddMonths(-$offset).ToString('yyyy-MM')
        $report=Get-Page $s ('/reports?month='+$period)
        Check ($report.StatusCode -eq 200) 'Historical report failed'
    }
    Check ((Get-Page $s '/budgets').Content.Contains('Approaching limit')) 'Near-budget fixture absent'
    Check ((Get-Page $s '/budgets').Content.Contains('Over budget')) 'Over-budget fixture absent'
    "$demo verified with 40 expenses and 10 income entries"
}
"Live verification passed. Synthetic QA usernames: $name, $otherName"
