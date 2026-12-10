import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Student Management System: Java backend.
 * Serves the frontend files and a REST API at /api/students.
 */
public class Main {
    private static final int PORT = 8080;
    private static StudentDao dao;
    private static Path frontendDir;

    public static void main(String[] args) throws Exception {
        frontendDir = Paths.get(args.length > 0 ? args[0] : "frontend").toAbsolutePath().normalize();
        dao = new StudentDao("students.db");

        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/api/students", Main::handleApi);
        server.createContext("/", Main::handleStatic);
        server.start();
        System.out.println("Student Management System running at http://localhost:" + PORT);
    }

    // ---------- REST API ----------

    private static void handleApi(HttpExchange ex) throws IOException {
        try {
            String method = ex.getRequestMethod();
            String rest = ex.getRequestURI().getPath().substring("/api/students".length());
            if (rest.startsWith("/")) rest = rest.substring(1);

            if (rest.isEmpty()) {
                if (method.equals("GET")) {
                    String q = queryParam(ex.getRequestURI().getRawQuery(), "q");
                    send(ex, 200, Json.toJson(dao.findAll(q)));
                } else if (method.equals("POST")) {
                    Student s = readStudent(ex, 0);
                    send(ex, 201, Json.toJson(dao.create(s)));
                } else {
                    send(ex, 405, Json.error("Method not allowed"));
                }
                return;
            }

            int id;
            try {
                id = Integer.parseInt(rest);
            } catch (NumberFormatException e) {
                send(ex, 400, Json.error("Invalid student id"));
                return;
            }

            if (method.equals("GET")) {
                Student s = dao.findById(id);
                if (s == null) send(ex, 404, Json.error("Student not found"));
                else send(ex, 200, Json.toJson(s));
            } else if (method.equals("PUT")) {
                Student s = readStudent(ex, id);
                if (dao.update(s)) send(ex, 200, Json.toJson(s));
                else send(ex, 404, Json.error("Student not found"));
            } else if (method.equals("DELETE")) {
                if (dao.delete(id)) send(ex, 200, "{\"deleted\":true}");
                else send(ex, 404, Json.error("Student not found"));
            } else {
                send(ex, 405, Json.error("Method not allowed"));
            }
        } catch (IllegalArgumentException e) {
            send(ex, 400, Json.error(e.getMessage()));
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE")) {
                send(ex, 409, Json.error("A student with this email already exists"));
            } else {
                e.printStackTrace();
                send(ex, 500, Json.error("Database error"));
            }
        } catch (Exception e) {
            e.printStackTrace();
            send(ex, 500, Json.error("Server error"));
        }
    }

    /** Reads the request body, validates it and builds a Student. */
    private static Student readStudent(HttpExchange ex, int id) throws IOException {
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> data = Json.parseObject(body);

        String name = data.getOrDefault("name", "").trim();
        String email = data.getOrDefault("email", "").trim();
        String phone = data.getOrDefault("phone", "").trim();
        String course = data.getOrDefault("course", "").trim();

        if (name.isEmpty()) throw new IllegalArgumentException("Name is required");
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) throw new IllegalArgumentException("Enter a valid email address");
        if (!phone.isEmpty() && !phone.matches("^[0-9+\\- ]{7,15}$")) throw new IllegalArgumentException("Enter a valid phone number");
        if (course.isEmpty()) throw new IllegalArgumentException("Course is required");

        int year;
        try {
            year = Integer.parseInt(data.getOrDefault("year", ""));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Year must be a number from 1 to 4");
        }
        if (year < 1 || year > 4) throw new IllegalArgumentException("Year must be a number from 1 to 4");

        return new Student(id, name, email, phone, course, year);
    }

    private static String queryParam(String rawQuery, String key) {
        if (rawQuery == null) return "";
        for (String pair : rawQuery.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv[0].equals(key) && kv.length == 2) {
                return URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
            }
        }
        return "";
    }

    private static void send(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    // ---------- Static files (frontend) ----------

    private static void handleStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";

        Path file = frontendDir.resolve(path.substring(1)).normalize();
        if (!file.startsWith(frontendDir) || !Files.isRegularFile(file)) {
            byte[] msg = "404 Not Found".getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(404, msg.length);
            try (OutputStream os = ex.getResponseBody()) { os.write(msg); }
            return;
        }

        byte[] bytes = Files.readAllBytes(file);
        ex.getResponseHeaders().set("Content-Type", contentType(file.toString()));
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    private static String contentType(String name) {
        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".css"))  return "text/css; charset=utf-8";
        if (name.endsWith(".js"))   return "application/javascript; charset=utf-8";
        if (name.endsWith(".svg"))  return "image/svg+xml";
        return "application/octet-stream";
    }
}
