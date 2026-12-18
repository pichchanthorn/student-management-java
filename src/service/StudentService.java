package service;

import model.Student;

import java.util.List;

public abstract class StudentService {
    public abstract List<Student> getAllStudents();

    public abstract Student getStudentById(int id);

    public abstract void saveStudent(Student student);

    void updateStudent(Student student){};

    void deleteStudent(int id){};
}
