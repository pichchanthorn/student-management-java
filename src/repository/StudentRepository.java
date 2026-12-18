package repository;

import model.Student;

import java.util.List;

public interface StudentRepository {
    List<Student> findAll();

    Student findById(int id);

    void save(Student student); // update/insert

    void delete(int id);
}
