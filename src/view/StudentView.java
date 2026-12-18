package view;

import controller.StudentController;
import model.Student;

import java.util.List;
import java.util.Scanner;

public class StudentView {
    Scanner scanner = new Scanner(System.in);
    public final StudentController studentController = new StudentController();

    public void run() {
        int option = 0;
        while (option != 3){
            selectOption();
            option = scanner.nextInt();
            switch (option) {
                case 1:
                    formStudentView();
                    break;
                case 2:
                    listStudentView(studentController.getAllStudents());
                    break;
                case 5:
                    detailsStudentView();
                    break;
                default:
                    System.out.println("3. Invalid option");
            }
        }
    }

    public void listStudentView(List<Student> students) {
        System.out.println("2. List Student");
        System.out.println("---------------------------");
        for (Student student1 : students) {
            student1.printInfo();
        }
        System.out.println("---------------------------");
    }

    public void detailsStudentView() {
        System.out.print("Enter student id: ");
        int id = scanner.nextInt();
        Student student = studentController.getStudentById(id);
        if(student == null){
            System.out.println("Student not found");
        }else {
            System.out.println("5. Detail Student");
            System.out.println("------------------------");
            student.printInfo();
            System.out.println("------------------------");
        }
    }

    public void formStudentView() {
        System.out.println("1. Add Student");
        Student student = new Student();
        System.out.print("Enter student name: ");
        String name = scanner.next();
        student.setName(name);
        System.out.print("Enter student age: ");
        int age = scanner.nextInt();
        student.setAge(age);
        studentController.saveStudent(student);
    }

    public static void selectOption() {
        System.out.println("================");
        System.out.println("1. Add Student");
        System.out.println("2. List Student");
        System.out.println("3. Delete Student");
        System.out.println("4. Update Student");
        System.out.println("5. Detail Student");
        System.out.println("6. Exit");
        System.out.println("================");
        System.out.print("Select option: ");
    }
}
