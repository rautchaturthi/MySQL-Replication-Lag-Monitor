# MySQL Replication Lag Monitor (Java + JDBC)

A small Maven-based Java program that checks MySQL replica replication lag every 60 seconds and changes its active database target to the master when lag is greater than 30 seconds.

## Features

- Connects to the MySQL replica using JDBC.
- Runs `SHOW SLAVE STATUS` and reads `Seconds_Behind_Master`.
- Prints the replication lag to the console once per minute.
- Switches the active target to the master when lag is greater than 30 seconds.
- Treats a missing/NULL lag value or replica connection failure as an unsafe replica state and attempts master failover.
- Switches back to the replica when its lag returns to 30 seconds or less and its connection test succeeds.
- Supports newer MySQL versions using `SHOW REPLICA STATUS` / `Seconds_Behind_Source` as a fallback.
- Reads credentials from environment variables rather than hard-coding them.

## Requirements

- Java 17 or later
- Maven
- MySQL master and replica servers configured for replication
- A MySQL account allowed to connect to both servers and run the replication status command on the replica

## Configuration

Set these environment variables before running:

| Variable | Description |
|---|---|
| `REPLICA_JDBC_URL` | JDBC URL of the replica |
| `MASTER_JDBC_URL` | JDBC URL of the master |
| `DB_USERNAME` | MySQL username |
| `DB_PASSWORD` | MySQL password |

Example values are in `.env.example`. Update the host, port, and database name to match your setup.

### Windows PowerShell

```powershell
$env:REPLICA_JDBC_URL="jdbc:mysql://localhost:3307/your_database"
$env:MASTER_JDBC_URL="jdbc:mysql://localhost:3306/your_database"
$env:DB_USERNAME="your_mysql_username"
$env:DB_PASSWORD="your_mysql_password"
```

### macOS / Linux

```bash
export REPLICA_JDBC_URL="jdbc:mysql://localhost:3307/your_database"
export MASTER_JDBC_URL="jdbc:mysql://localhost:3306/your_database"
export DB_USERNAME="your_mysql_username"
export DB_PASSWORD="your_mysql_password"
```

## Run

From the project root:

```bash
mvn clean package
mvn exec:java -Dexec.mainClass="com.example.replication.ReplicationLagMonitor"
```

Alternatively, compile/package with Maven and run the class from your IDE after setting the environment variables in the run configuration.

## Example console output

```text
MySQL Replication Lag Monitor started.
Lag threshold: 30 seconds
Polling interval: 60 seconds
[2026-12-07 11:00:00] Seconds_Behind_Master = 8 seconds
[2026-12-07 11:00:00] Replica lag is within limit; continuing to use REPLICA.
[2026-12-07 11:01:00] Seconds_Behind_Master = 42 seconds
[2026-12-07 11:01:00] Lag exceeds 30 seconds. Switching to MASTER.
[2026-12-07 11:01:00] Active database target is now MASTER.
```

## Important implementation note

This is a compact demonstration of lag monitoring and endpoint selection. The `switchToMaster` / `switchToReplica` methods test the destination connection and update the `activeTarget` state. In a production application, all application queries must obtain connections through a shared connection manager or routing `DataSource` that reads this state; simply changing a string cannot redirect connections already opened elsewhere. Also configure replication and failover permissions on the MySQL servers separately.

`Seconds_Behind_Master` can be `NULL` when replication is stopped or the replica cannot report lag, so this program fails over in that situation rather than treating it as zero.
