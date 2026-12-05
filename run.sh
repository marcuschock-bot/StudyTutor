#!/bin/bash
# StudyTutor launcher
# Copy .env.example to .env and enter your provider key locally.
cd "$(dirname "$0")"
java -cp "build:lib/gson-2.13.2.jar" App "${1:-8080}"
