package view;

import controller.StudentController;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import model.Student;

public class StudentSwingView extends JFrame {

    private final StudentController studentController = new StudentController();

    private final DefaultTableModel tableModel =
            new DefaultTableModel(new String[]{"ID", "Name", "Age"}, 0);
    private final JTable table = new JTable(tableModel);

    private final JTextField nameField = new JTextField(12);
    private final JTextField ageField = new JTextField(4);

    public StudentSwingView() {
        setTitle("Student Management");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(520, 380);
        setLocationRelativeTo(null);

        JPanel formPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        formPanel.add(new JLabel("Name:"));
        formPanel.add(nameField);
        formPanel.add(new JLabel("Age:"));
        formPanel.add(ageField);

        JButton addButton = new JButton("Add Student");
        JButton refreshButton = new JButton("Refresh");
        formPanel.add(addButton);
        formPanel.add(refreshButton);

        add(formPanel, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        addButton.addActionListener(e -> addStudent());
        refreshButton.addActionListener(e -> loadStudents());

        loadStudents();
    }

    private void loadStudents() {
        tableModel.setRowCount(0);
        List<Student> students = studentController.getAllStudents();
        for (Student s : students) {
            tableModel.addRow(new Object[]{s.getId(), s.getName(), s.getAge()});
        }
    }

    private void addStudent() {
        String name = nameField.getText().trim();
        String ageText = ageField.getText().trim();
        if (name.isEmpty() || ageText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter name and age.");
            return;
        }
        try {
            Student student = new Student();
            student.setName(name);
            student.setAge(Integer.parseInt(ageText));
            studentController.saveStudent(student);
            nameField.setText("");
            ageField.setText("");
            loadStudents();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Age must be a number.");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new StudentSwingView().setVisible(true));
    }
}
