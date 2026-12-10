#!/bin/bash
# Compile and start the Student Management System (Java 11 or newer)
mkdir -p out
javac -cp lib/sqlite-jdbc.jar -d out backend/*.java || exit 1
java -cp "out:lib/sqlite-jdbc.jar" Main frontend
