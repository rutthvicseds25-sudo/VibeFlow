# VibeFlow

VibeFlow is a Java desktop app for building music setlists and reviewing how smoothly songs transition by tempo, energy, and musical key.

## Features

- **Dashboard:** Live song and setlist counts, combined setlist runtime, average smoothness, energy progression, and recent setlists.
- **Song Library:** Add, edit, delete, search, and sort songs with title, artist, BPM, musical key, energy, duration, and genre.
- **My Setlists:** Create and edit setlists, set a target runtime, add and remove library songs, reorder tracks, prevent duplicates, and track remaining or over-target time.
- **Flow Analyzer:** Analyze consecutive transitions using BPM (40%), energy (35%), and key compatibility (25%), with scores, labels, and explanations.
- **Auto-Optimize:** Compare a greedy nearest-neighbour sequence with the current order; accept or keep the existing sequence.
- **Reports:** Review track order, durations, runtime, flow scores, and warnings; export a plain-text report.
- **Persistent data:** Songs, setlists, and ordered song membership are stored in SQLite.

## Technologies

- Java 17 and Swing
- Maven
- JDBC with Xerial SQLite
- JUnit 5

## Requirements

- JDK 17 or later
- Apache Maven

## Setup, build, and run

Clone the repository and move into the project directory:

```shell
git clone https://github.com/rutthvicseds25-sudo/VibeFlow.git
cd VibeFlow
```

Run the automated tests and create the self-contained executable JAR:

```shell
mvn clean test
mvn clean package
```

Launch VibeFlow from the project directory:

```shell
java -jar target/vibeflow-1.0.0-SNAPSHOT.jar
```

The packaged JAR contains the SQLite JDBC driver, service registration, and native libraries needed at runtime.

## Database

On first launch, VibeFlow creates its database directory and schema automatically. The database is located at:

```text
${user.home}/.vibeflow/vibeflow.db
```

For the default Windows user profile, this is `%USERPROFILE%\.vibeflow\vibeflow.db`. Database initialization failures are reported rather than silently switching to in-memory storage.

## Project structure

```text
src/
  main/java/com/vibeflow/
    database/    SQLite connection and schema management
    engine/      Setlist optimization
    enums/       Musical keys, sort options, and transition labels
    model/       Songs, setlists, and analysis results
    repository/  Repository contracts and storage implementations
    service/     Catalog, setlist, transition, and report logic
    ui/          Swing screens and shared theme components
  test/java/     Unit, regression, and SQLite persistence tests
```

## Team

- Rutthvi T
- Sudiksha Lande
- Charis Sthuthi Israel
