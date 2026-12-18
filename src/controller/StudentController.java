package controller;

import model.Student;
import service.StudentService;
import service.StudentServiceImpl;

import java.util.List;

public class StudentController {
    private final StudentService studentService = new StudentServiceImpl();

    public List<Student> getAllStudents() {
        return studentService.getAllStudents();
    }

    public Student getStudentById(int id) {
        return studentService.getStudentById(id);
    }

    public void saveStudent(Student student) {
        studentService.saveStudent(student);
    }
}
