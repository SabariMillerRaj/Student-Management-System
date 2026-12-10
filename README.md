# Student Management System

Frontend: HTML, CSS, JavaScript
Backend: Core Java (built-in HttpServer + JDBC)
Database: SQLite (file `students.db`, created automatically)

## Run
Requires JDK 11 or newer.

- Windows: double-click `run.bat` (or run it in a terminal)
- Mac / Linux: `./run.sh`

Then open http://localhost:8080

## Project structure
backend/Main.java        HTTP server and REST API routes
backend/StudentDao.java  All SQL (CRUD with PreparedStatement)
backend/Student.java     Student model
backend/Json.java        Small JSON helper
frontend/                index.html, style.css, app.js
lib/sqlite-jdbc.jar      JDBC driver for SQLite

## API
GET    /api/students?q=text   list / search
POST   /api/students          create
PUT    /api/students/{id}     update
DELETE /api/students/{id}     delete
