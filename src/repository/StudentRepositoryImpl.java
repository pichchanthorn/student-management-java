package repository;

import db.DbConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.Student;

public class StudentRepositoryImpl implements StudentRepository {

    private final DbConnection dbConnection = new DbConnection();

    private Connection getConnection() {
        Connection con = dbConnection.con();
        if (con == null) {
            throw new IllegalStateException("Cannot connect to database");
        }
        return con;
    }

    private Student mapRow(ResultSet rs) throws SQLException {
        Student student = new Student();
        student.setId(rs.getInt("id"));
        student.setName(rs.getString("name"));
        student.setAge(rs.getInt("age"));
        return student;
    }

    @Override
    public List<Student> findAll() {
        List<Student> students = new ArrayList<>();
        String sql = "SELECT id, name, age FROM student ORDER BY id";
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                students.add(mapRow(rs));
            }
        } catch (SQLException e) {
            System.out.println("findAll error : " + e);
        }
        return students;
    }

    @Override
    public Student findById(int id) {
        String sql = "SELECT id, name, age FROM student WHERE id = ?";
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            System.out.println("findById error : " + e);
        }
        return null;
    }

    @Override
    public void save(Student student) {
        String sql;
        if (student.getId() == 0) {
            sql = "INSERT INTO student (name, age) VALUES (?, ?)";
        } else {
            sql = "UPDATE student SET name = ?, age = ? WHERE id = ?";
        }
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, student.getName());
            ps.setInt(2, student.getAge());
            if (student.getId() != 0) {
                ps.setInt(3, student.getId());
            }
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("save error : " + e);
        }
    }

    @Override
    public void delete(int id) {
        String sql = "DELETE FROM student WHERE id = ?";
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("delete error : " + e);
        }
    }
}