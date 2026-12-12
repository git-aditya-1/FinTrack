# Running FinTrack

Install a JDK that supports Java 17 compilation and put its `bin` directory on your path. The recorded H2 build used JDK 26. In Windows PowerShell, clone the repository and change to the project root. The included Maven Wrapper downloads Maven and the project dependencies on first use.

```powershell
git clone https://github.com/git-aditya-1/FinTrack.git
Set-Location FinTrack
java -version
```

| Profile | Storage | Verification |
| --- | --- | --- |
| `mysql` | MySQL through Connector/J, configured with `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` | Intended deployment database. Native runtime verification is pending. |
| `demo` (default) | File-based H2 at `jdbc:h2:file:./data/fintrack;MODE=MySQL` | Verified local demo with persistent synthetic records. |
| `test` | In-memory H2 | Activated by the automated test resources. |

## MySQL setup

For a local deployment, install MySQL Server 8.4 and its command-line client, start the MySQL service, then sign in with an account permitted to create a schema and a database user. [MySQL installation guide](https://dev.mysql.com/doc/refman/8.4/en/installing.html)

```powershell
mysql -u root -p
```

Run the following in the MySQL client for a new installation. Store the generated password from `CREATE USER` in your password manager. The application account receives data and schema migration privileges scoped to `fintrack`. [MySQL account creation](https://dev.mysql.com/doc/refman/8.4/en/create-user.html) · [Schema-level grants](https://dev.mysql.com/doc/refman/8.4/en/grant.html)

```sql
CREATE DATABASE fintrack CHARACTER SET utf8mb4;
CREATE USER 'fintrack_app'@'localhost' IDENTIFIED BY RANDOM PASSWORD;
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
  ON fintrack.* TO 'fintrack_app'@'localhost';
```

In a fresh PowerShell session in the project root, enter that password at the prompt. The child JVM receives the connection settings as environment variables. The `.env.example` template documents the names, and FinTrack reads the values from the process environment. [PowerShell credential prompt](https://learn.microsoft.com/en-us/powershell/module/microsoft.powershell.security/get-credential)

```powershell
$fintrackCredential = Get-Credential -UserName 'fintrack_app' -Message 'Local FinTrack MySQL account'
$env:DB_URL = 'jdbc:mysql://localhost:3306/fintrack'
$env:DB_USERNAME = $fintrackCredential.UserName
$env:DB_PASSWORD = $fintrackCredential.GetNetworkCredential().Password
try {
    .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=mysql"
} finally {
    Remove-Item Env:DB_PASSWORD, Env:DB_USERNAME, Env:DB_URL -ErrorAction SilentlyContinue
    Remove-Variable fintrackCredential
}
```

On startup, Flyway applies V1–V5 to the new schema and Hibernate validates the mappings. The migrations create the shared categories and user role. Use registration to create the first application account. [Register locally](http://127.0.0.1:8080/register)

## Standalone H2 demo

From a shell using the default profile, start the application and open the local login page. Both public demo logins and their synthetic records are created only under the demo profile. [Login](http://127.0.0.1:8080/login) · [Demo accounts and dataset](DEMO_DATA.md)

```powershell
.\mvnw.cmd spring-boot:run
```

The application binds to `127.0.0.1:8080`. Account and financial changes persist in `data/fintrack.mv.db` relative to the working directory. Use the same directory on subsequent starts. Stop the application before copying the file for a backup or opening it with a second instance. The database and backups stay outside Git. [Local health endpoint](http://127.0.0.1:8080/actuator/health)

## Tests and packaging

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd clean package
java -jar target/fintrack-0.0.1-SNAPSHOT.jar
```

Both Maven commands run the tests on in-memory H2. The packaged JAR uses the default demo profile when started without an explicit profile. The `prod` profile group includes `mysql` and enables secure session cookies for HTTPS deployments.

The live workflow script exercises registration and financial mutations using newly created synthetic accounts. Run it against a disposable local demo database when repeating those checks. [Live verification script](../scripts/verify-live.ps1) · [Recorded verification results](PROGRESS.md)
