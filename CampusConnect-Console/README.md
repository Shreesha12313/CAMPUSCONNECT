# CampusConnect Console Prototype

This is the original standalone Java console application, kept separate from the Spring Boot web project.

## Build and run

From this directory, use the Maven Wrapper from the parent project:

```powershell
..\mvnw.cmd clean compile
java -cp target\classes main.Main
```

The console prototype stores complaint data in `complaints.dat` in the current working directory. Run it from this directory to keep its data separate from the Spring Boot project.
