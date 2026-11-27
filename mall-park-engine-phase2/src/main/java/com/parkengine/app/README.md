# Application Bootstrap / Demo

This package contains the runnable composition example.

## `MallParkEngineDemo`

The `main` method manually creates a floor and spots, registers the display observer, constructs the in-memory session store and application services, admits a bike, processes an exit, and prints the final state. It demonstrates object wiring and the complete happy path.

Run from the repository root after compiling production sources:

```bash
mkdir -p target/classes
find src/main/java -name "*.java" -print0 | xargs -0 javac --release 17 -Xlint:all -Werror -d target/classes
java -cp target/classes com.parkengine.app.MallParkEngineDemo
```

This is a console demonstration, not a production server or Spring Boot bootstrap. See [architecture](../../../../../../docs/ARCHITECTURE.md) and [workflow diagrams](../../../../../../docs/WORKFLOWS.md).
