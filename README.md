# MySQL Replication Lag Monitor using Java and JDBC

## Project Overview
This project is a Java-based MySQL Replication Lag Monitor that monitors the replication delay between a MySQL master and slave (replica) server.

It checks the replication lag every 60 seconds using JDBC. If the replication lag exceeds 30 seconds, the program attempts to switch the active database connection to the master server.

## Features
- Connects to a MySQL slave (replica) using JDBC.
- Executes `SHOW SLAVE STATUS` to retrieve replication information.
- Extracts the `Seconds_Behind_Master` value.
- Displays replication lag in seconds on the console.
- Checks replication status every 60 seconds.
- Switches the active database target to the master if lag exceeds 30 seconds.
- Handles connection failures and NULL replication lag.
- Supports newer MySQL syntax using `SHOW REPLICA STATUS`.

## Technologies Used
- Java 17
- MySQL
- JDBC (Java Database Connectivity)
- Maven
- MySQL Connector/J

## Project Structure

```text
mysql-replication-lag-monitor/
│
├── src/
│   └── main/
│       └── java/
│           └── com/example/replication/
│               └── ReplicationLagMonitor.java
│
├── pom.xml
├── README.md
├── .env.example
└── .gitignore
```

## How It Works

1. Establishes a JDBC connection to the MySQL replica.
2. Executes the `SHOW SLAVE STATUS` query.
3. Retrieves the `Seconds_Behind_Master` field.
4. Prints the replication lag in seconds.
5. Checks whether the lag exceeds 30 seconds.
6. If the lag exceeds 30 seconds, attempts to switch the active database target to the master.
7. Repeats the monitoring process every 60 seconds.

## Configuration

Configure the following environment variables:

| Variable | Description |
|---|---|
| REPLICA_JDBC_URL | MySQL replica connection URL |
| MASTER_JDBC_URL | MySQL master connection URL |
| DB_USERNAME | MySQL username |
| DB_PASSWORD | MySQL password |

Example:

```text
REPLICA_JDBC_URL=jdbc:mysql://localhost:3307/database
MASTER_JDBC_URL=jdbc:mysql://localhost:3306/database
DB_USERNAME=root
DB_PASSWORD=your_password
```

Never upload actual database passwords to GitHub.

## How to Run

**Step 1:** Install Java 17 or later and Maven.

**Step 2:** Clone the repository.

```bash
git clone https://github.com/YOUR_USERNAME/mysql-replication-lag-monitor.git
```

**Step 3:** Open the project in IntelliJ IDEA or Eclipse.

**Step 4:** Configure the required environment variables.

**Step 5:** Build the project.

```bash
mvn clean package
```

**Step 6:** Run the Java main class:

```text
com.example.replication.ReplicationLagMonitor
```

## Expected Output

```text
MySQL Replication Lag Monitor started.
Lag threshold: 30 seconds
Polling interval: 60 seconds

[2026-12-07 11:00:00] Seconds_Behind_Master = 8 seconds
[2026-12-07 11:01:00] Seconds_Behind_Master = 42 seconds
[2026-12-07 11:01:00] Lag exceeds 30 seconds. Switching to MASTER.
[2026-12-07 11:01:00] Active database target is now MASTER.
```

## Future Improvements
- Implement automatic reconnection.
- Integrate connection pooling.
- Add email or dashboard alerts.
- Implement production-ready database connection routing.
- Maintain detailed replication monitoring logs.

## Conclusion

The MySQL Replication Lag Monitor demonstrates how Java and JDBC can be used to monitor database replication performance and respond to replication delays through master database failover.
