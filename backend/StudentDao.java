import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** All SQL lives here: the CRUD operations on the students table. */
public class StudentDao {
    private final String url;

    public StudentDao(String dbFile) throws SQLException {
        this.url = "jdbc:sqlite:" + dbFile;
        createTable();
        seedIfEmpty();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    private void createTable() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS students ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL,"
                + "email TEXT NOT NULL UNIQUE,"
                + "phone TEXT,"
                + "course TEXT NOT NULL,"
                + "year INTEGER NOT NULL)";
        try (Connection c = connect(); Statement st = c.createStatement()) {
            st.execute(sql);
        }
    }

    private void seedIfEmpty() throws SQLException {
        try (Connection c = connect(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM students")) {
            if (rs.next() && rs.getInt(1) > 0) return;
        }
        create(new Student(0, "Priya Nair", "priya.nair@example.com", "9876543210", "Computer Science", 3));
        create(new Student(0, "Arjun Kumar", "arjun.kumar@example.com", "9123456780", "Electronics", 2));
        create(new Student(0, "Meena Iyer", "meena.iyer@example.com", "9988776655", "Mechanical", 4));
    }

    // READ (all, with optional search)
    public List<Student> findAll(String query) throws SQLException {
        String sql = "SELECT * FROM students WHERE name LIKE ? OR email LIKE ? OR course LIKE ? ORDER BY id DESC";
        List<Student> list = new ArrayList<>();
        String like = "%" + (query == null ? "" : query) + "%";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    // READ (one)
    public Student findById(int id) throws SQLException {
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement("SELECT * FROM students WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    // CREATE
    public Student create(Student s) throws SQLException {
        String sql = "INSERT INTO students (name, email, phone, course, year) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, s);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) s.id = keys.getInt(1);
            }
        }
        return s;
    }

    // UPDATE
    public boolean update(Student s) throws SQLException {
        String sql = "UPDATE students SET name = ?, email = ?, phone = ?, course = ?, year = ? WHERE id = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, s);
            ps.setInt(6, s.id);
            return ps.executeUpdate() > 0;
        }
    }

    // DELETE
    public boolean delete(int id) throws SQLException {
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement("DELETE FROM students WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private void bind(PreparedStatement ps, Student s) throws SQLException {
        ps.setString(1, s.name);
        ps.setString(2, s.email);
        ps.setString(3, s.phone);
        ps.setString(4, s.course);
        ps.setInt(5, s.year);
    }

    private Student map(ResultSet rs) throws SQLException {
        return new Student(rs.getInt("id"), rs.getString("name"), rs.getString("email"),
                rs.getString("phone"), rs.getString("course"), rs.getInt("year"));
    }
}
