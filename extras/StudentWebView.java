import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import controller.StudentController;
import model.Student;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Optional web interface for the Student Management app (not part of the lecturer's lesson).
// It only talks to StudentController, the same way the console view does.
public class StudentWebView {

    private static final int PORT = 8081;
    private static final StudentController studentController = new StudentController();

    public static void main(String[] args) throws IOException {
        // Create the HTTP server on the port above
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        // One handler per URL: "/" shows the page, "/add" saves a student
        server.createContext("/add", StudentWebView::handleAdd);
        server.createContext("/", StudentWebView::handleHome);

        server.start();
        System.out.println("Open http://localhost:" + PORT);
    }

    // ------------------------------------------------------------------
    // Request handlers
    // ------------------------------------------------------------------

    // GET / -> show the page (header, stats, form, table)
    private static void handleHome(HttpExchange exchange) throws IOException {
        // "/" also matches every unknown path, so only accept the exact root path
        if (!exchange.getRequestURI().getPath().equals("/")) {
            sendText(exchange, 404, "Not found");
            return;
        }
        if (!exchange.getRequestMethod().equals("GET")) {
            sendText(exchange, 405, "Method not allowed");
            return;
        }

        // Read ?msg=... or ?error=... from the address. We never print the value
        // back into the page: we only compare it with known words.
        String rawQuery = exchange.getRequestURI().getRawQuery();
        Map<String, String> query = parseForm(rawQuery == null ? "" : rawQuery);
        String alert = renderAlert(query.get("msg"), query.get("error"));

        sendHtml(exchange, 200, renderPage(alert));
    }

    // POST /add -> read the form, validate, save the student, then redirect back to "/"
    private static void handleAdd(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equals("POST")) {
            sendText(exchange, 405, "Method not allowed");
            return;
        }

        // Read the body, for example: name=Sok&age=20
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> form = parseForm(body);

        String name = form.getOrDefault("name", "").trim();
        String ageText = form.getOrDefault("age", "").trim();

        // Save only when the name is valid and the age is a number from 1 to 120
        String result = "error=invalid";
        if (isValidName(name) && isValidAge(ageText)) {
            try {
                Student student = new Student();
                student.setName(name);
                student.setAge(Integer.parseInt(ageText));
                studentController.saveStudent(student);
                result = "msg=added";
            } catch (RuntimeException e) {
                // for example the database is not running
                result = "error=db";
            }
        }

        // 303 See Other: the browser goes back to the home page with GET
        exchange.getResponseHeaders().set("Location", "/?" + result);
        exchange.sendResponseHeaders(303, -1);
        exchange.close();
    }

    // The name must not be empty and must fit the VARCHAR(100) column
    private static boolean isValidName(String name) {
        return !name.isEmpty() && name.length() <= 100;
    }

    // The age must be a whole number from 1 to 120 (same rule as the HTML form)
    private static boolean isValidAge(String ageText) {
        try {
            int age = Integer.parseInt(ageText);
            return age >= 1 && age <= 120;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    // Turn "name=Sok&age=20" into a Map (decoded with UTF-8)
    private static Map<String, String> parseForm(String body) {
        Map<String, String> result = new HashMap<>();
        for (String pair : body.split("&")) {
            if (pair.isEmpty()) {
                continue;
            }
            String[] parts = pair.split("=", 2);
            try {
                String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
                String value = parts.length > 1 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";
                result.put(key, value);
            } catch (IllegalArgumentException e) {
                // broken % sequence -> ignore this pair
            }
        }
        return result;
    }

    // ------------------------------------------------------------------
    // HTML rendering (each method builds one part of the page)
    // ------------------------------------------------------------------

    // Build the whole HTML page
    private static String renderPage(String alertHtml) {
        List<Student> students = List.of();
        String loadError = "";
        try {
            students = studentController.getAllStudents();
        } catch (RuntimeException e) {
            // for example the database is not running
            loadError = "<div class=\"notice\">Cannot load students: "
                + escapeHtml(String.valueOf(e.getMessage())) + "</div>\n";
        }

        return "<!DOCTYPE html>\n"
            + "<html lang=\"en\">\n<head>\n"
            + "<meta charset=\"UTF-8\">\n"
            + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n"
            + "<title>Student Management</title>\n"
            + "<style>\n" + CSS + "</style>\n"
            + "</head>\n<body>\n"
            + alertHtml
            + renderHeader()
            + "<main class=\"wrap\">\n"
            + loadError
            + renderStats(students)
            + renderForm()
            + renderStudentsCard(students)
            + "</main>\n"
            + "<footer>Optional web interface - not part of the lecturer's lesson</footer>\n"
            + "<script>\n" + JS + "</script>\n"
            + "</body>\n</html>\n";
    }

    // Gradient banner with the title and subtitle
    private static String renderHeader() {
        return "<header class=\"hero\"><div class=\"wrap\">\n"
            + "<h1>Student Management</h1>\n"
            + "<p>OOP Using Java | MVC + JDBC + PostgreSQL</p>\n"
            + "</div></header>\n";
    }

    // Green or red message at the top. The text is fixed in the code, never taken from the URL.
    private static String renderAlert(String msg, String error) {
        if ("added".equals(msg)) {
            return "<div id=\"alert\" class=\"alert ok\">Student added successfully.</div>\n";
        }
        if ("invalid".equals(error)) {
            return "<div id=\"alert\" class=\"alert bad\">Invalid input. Enter a name and an age from 1 to 120.</div>\n";
        }
        if ("db".equals(error)) {
            return "<div id=\"alert\" class=\"alert bad\">Could not save the student. Is the database running?</div>\n";
        }
        return "";
    }

    // Two stat cards: total students and average age (calculated here in Java)
    private static String renderStats(List<Student> students) {
        String total = "-";
        String average = "-";
        if (!students.isEmpty()) {
            total = String.valueOf(students.size());
            double sum = 0;
            for (Student student : students) {
                sum += student.getAge();
            }
            average = String.format(Locale.ROOT, "%.1f", sum / students.size());
        }
        return "<section class=\"stats\">\n"
            + "<div class=\"card stat\"><span class=\"stat-label\">Total Students</span>"
            + "<span class=\"stat-value\">" + total + "</span></div>\n"
            + "<div class=\"card stat\"><span class=\"stat-label\">Average Age</span>"
            + "<span class=\"stat-value\">" + average + "</span></div>\n"
            + "</section>\n";
    }

    // "Add Student" card with the form
    private static String renderForm() {
        return "<section class=\"card\">\n<h2>Add Student</h2>\n"
            + "<form method=\"POST\" action=\"/add\" class=\"form\">\n"
            + "<div class=\"field\"><label for=\"name\">Name</label>"
            + "<input type=\"text\" id=\"name\" name=\"name\" placeholder=\"e.g. Sok Dara\""
            + " maxlength=\"100\" required></div>\n"
            + "<div class=\"field\"><label for=\"age\">Age</label>"
            + "<input type=\"number\" id=\"age\" name=\"age\" placeholder=\"1 - 120\""
            + " min=\"1\" max=\"120\" required></div>\n"
            + "<button type=\"submit\">Add Student</button>\n"
            + "</form>\n</section>\n";
    }

    // "Students" card: title, count badge, search box and the table (or the empty state)
    private static String renderStudentsCard(List<Student> students) {
        int count = students.size();
        String label = count == 1 ? " student" : " students";
        String content;
        if (students.isEmpty()) {
            content = renderEmptyState();
        } else {
            content = "<div class=\"table-wrap\">\n<table>\n"
                + "<thead><tr><th>ID</th><th>Name</th><th class=\"center\">Age</th></tr></thead>\n"
                + "<tbody id=\"studentRows\">\n" + renderRows(students) + "</tbody>\n"
                + "</table>\n</div>\n"
                + "<div id=\"noMatch\" class=\"empty\" hidden>No student matches your search.</div>\n";
        }
        return "<section class=\"card\">\n"
            + "<div class=\"card-head\">\n"
            + "<h2>Students <span id=\"badge\" class=\"badge\" data-total=\"" + count + "\">"
            + count + label + "</span></h2>\n"
            + "<input type=\"search\" id=\"search\" class=\"search\""
            + " placeholder=\"Search by name or ID\" aria-label=\"Search students\">\n"
            + "</div>\n"
            + content
            + "</section>\n";
    }

    // One table row per student, with a colored avatar
    private static String renderRows(List<Student> students) {
        StringBuilder rows = new StringBuilder();
        int index = 0;
        for (Student student : students) {
            // escape the name so it cannot inject HTML or scripts
            String name = escapeHtml(student.getName());
            // every second row gets the "alt" class (zebra stripes)
            String rowClass = index % 2 == 1 ? " class=\"alt\"" : "";
            rows.append("<tr").append(rowClass).append("><td>").append(student.getId()).append("</td>")
                .append("<td><div class=\"name-cell\"><span class=\"avatar\" style=\"--hue:")
                .append(avatarHue(student.getName()))
                .append("\">").append(escapeHtml(firstLetter(student.getName()))).append("</span>")
                .append("<span class=\"name-text\">").append(name).append("</span></div></td>")
                .append("<td class=\"center\">").append(student.getAge()).append("</td></tr>\n");
            index++;
        }
        return rows.toString();
    }

    // Friendly message when there are no students yet (&#127891; = graduation cap icon)
    private static String renderEmptyState() {
        return "<div class=\"empty\">\n"
            + "<div class=\"empty-icon\">&#127891;</div>\n"
            + "<strong>No students yet</strong>\n"
            + "<p>Use the Add Student form above to add the first one.</p>\n"
            + "</div>\n";
    }

    // First character of the name in capital letters (works for Khmer too)
    private static String firstLetter(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }
        String first = new String(Character.toChars(name.trim().codePointAt(0)));
        return first.toUpperCase(Locale.ROOT);
    }

    // A simple hash of the name gives a number from 0 to 359 (a color on the color wheel)
    private static int avatarHue(String name) {
        int hash = name == null ? 0 : name.hashCode();
        return Math.floorMod(hash, 360);
    }

    // Replace special characters so user text is shown as text, not as HTML
    private static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#39;");
    }

    // ------------------------------------------------------------------
    // Sending responses
    // ------------------------------------------------------------------

    // Send an HTML response encoded as UTF-8
    private static void sendHtml(HttpExchange exchange, int status, String html) throws IOException {
        send(exchange, status, "text/html; charset=UTF-8", html);
    }

    // Send a plain text response (used for errors)
    private static void sendText(HttpExchange exchange, int status, String text) throws IOException {
        send(exchange, status, "text/plain; charset=UTF-8", text);
    }

    private static void send(HttpExchange exchange, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    // ------------------------------------------------------------------
    // Page styles (colors are CSS variables, so dark mode only swaps the values)
    // ------------------------------------------------------------------
    private static final String CSS = """
        :root {
          --bg: #f3f4f8; --card: #ffffff; --text: #1f2937; --muted: #6b7280;
          --border: #e5e7eb; --input-bg: #ffffff; --th-bg: #f1f5f9;
          --zebra: #f9fafb; --hover: #eef2ff;
          --primary: #4f46e5; --primary-hover: #4338ca; --ring: rgba(79, 70, 229, 0.35);
          --hero-from: #4f46e5; --hero-to: #2563eb;
          --ok-bg: #dcfce7; --ok-text: #166534; --bad-bg: #fee2e2; --bad-text: #991b1b;
          --shadow: 0 1px 3px rgba(0, 0, 0, 0.08), 0 8px 24px rgba(0, 0, 0, 0.06);
        }
        @media (prefers-color-scheme: dark) {
          :root {
            --bg: #0f172a; --card: #1e293b; --text: #e5e7eb; --muted: #94a3b8;
            --border: #334155; --input-bg: #0f172a; --th-bg: #263449;
            --zebra: #223049; --hover: #312e81;
            --primary: #6366f1; --primary-hover: #818cf8; --ring: rgba(129, 140, 248, 0.45);
            --hero-from: #3730a3; --hero-to: #1d4ed8;
            --ok-bg: #14532d; --ok-text: #bbf7d0; --bad-bg: #7f1d1d; --bad-text: #fecaca;
            --shadow: 0 1px 3px rgba(0, 0, 0, 0.4), 0 8px 24px rgba(0, 0, 0, 0.3);
          }
        }
        * { box-sizing: border-box; }
        body {
          margin: 0; background: var(--bg); color: var(--text);
          font-family: system-ui, -apple-system, "Segoe UI", Roboto, "Helvetica Neue", Arial,
                       "Noto Sans Khmer", "Khmer OS", sans-serif;
          line-height: 1.5;
        }
        .wrap { max-width: 880px; margin: 0 auto; padding: 0 16px; }
        .hero {
          background: linear-gradient(135deg, var(--hero-from), var(--hero-to));
          color: #ffffff; padding: 36px 0 64px; text-align: center;
        }
        .hero h1 { margin: 0 0 6px; font-size: 2rem; letter-spacing: 0.3px; }
        .hero p { margin: 0; opacity: 0.9; }
        main { margin-top: -40px; padding-bottom: 8px; }
        .card {
          background: var(--card); border-radius: 14px; box-shadow: var(--shadow);
          padding: 20px 24px; margin-bottom: 20px;
        }
        h2 { margin: 0 0 16px; font-size: 1.1rem; display: flex; align-items: center; gap: 10px; }
        .stats { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
        .stats .card { margin-bottom: 20px; }
        .stat { display: flex; flex-direction: column; gap: 4px; }
        .stat-label { color: var(--muted); font-size: 0.85rem; text-transform: uppercase; letter-spacing: 0.5px; }
        .stat-value { font-size: 2rem; font-weight: 700; color: var(--primary); }
        .form { display: grid; grid-template-columns: 1fr 160px auto; gap: 16px; align-items: end; }
        .field { display: flex; flex-direction: column; gap: 6px; }
        label { font-size: 0.85rem; font-weight: 600; color: var(--muted); }
        input {
          width: 100%; padding: 10px 12px; font-size: 1rem; font-family: inherit;
          color: var(--text); background: var(--input-bg);
          border: 1px solid var(--border); border-radius: 10px; outline: none;
          transition: border-color 0.15s, box-shadow 0.15s;
        }
        input:focus { border-color: var(--primary); box-shadow: 0 0 0 4px var(--ring); }
        button {
          padding: 10px 22px; font-size: 1rem; font-family: inherit; font-weight: 600;
          color: #ffffff; background: var(--primary); border: 0; border-radius: 10px; cursor: pointer;
          transition: background 0.15s, transform 0.1s, box-shadow 0.15s;
        }
        button:hover { background: var(--primary-hover); box-shadow: 0 4px 12px var(--ring); }
        button:active { transform: translateY(1px); }
        button:focus-visible { outline: none; box-shadow: 0 0 0 4px var(--ring); }
        .card-head { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 16px; }
        .card-head h2 { margin: 0; }
        .badge {
          background: var(--hover); color: var(--primary); font-size: 0.8rem; font-weight: 600;
          padding: 2px 10px; border-radius: 999px;
        }
        .search { max-width: 260px; }
        .table-wrap { overflow-x: auto; border: 1px solid var(--border); border-radius: 12px; }
        table { width: 100%; border-collapse: collapse; min-width: 420px; }
        th, td { padding: 12px 14px; text-align: left; }
        th { background: var(--th-bg); font-size: 0.8rem; text-transform: uppercase; letter-spacing: 0.5px; color: var(--muted); }
        tbody tr.alt { background: var(--zebra); }
        tbody tr:hover { background: var(--hover); }
        .center { text-align: center; }
        .name-cell { display: flex; align-items: center; gap: 10px; }
        .avatar {
          flex: none; width: 34px; height: 34px; border-radius: 50%;
          display: inline-flex; align-items: center; justify-content: center;
          background: hsl(var(--hue), 60%, 45%); color: #ffffff; font-weight: 700;
        }
        .empty { text-align: center; color: var(--muted); padding: 32px 16px; }
        .empty strong { color: var(--text); }
        .empty p { margin: 4px 0 0; }
        .empty-icon { font-size: 2.5rem; }
        .alert {
          position: fixed; top: 16px; left: 50%; transform: translateX(-50%); z-index: 10;
          padding: 12px 20px; border-radius: 10px; font-weight: 600; box-shadow: var(--shadow);
          transition: opacity 0.4s;
        }
        .alert.ok { background: var(--ok-bg); color: var(--ok-text); }
        .alert.bad { background: var(--bad-bg); color: var(--bad-text); }
        .alert.hide { opacity: 0; }
        .notice { background: var(--bad-bg); color: var(--bad-text); padding: 12px 16px; border-radius: 10px; margin-bottom: 20px; }
        footer { text-align: center; color: var(--muted); font-size: 0.85rem; padding: 12px 16px 28px; }
        [hidden] { display: none !important; }
        @media (max-width: 600px) {
          .form { grid-template-columns: 1fr; }
          .search { max-width: none; width: 100%; }
          .hero h1 { font-size: 1.6rem; }
          .card { padding: 16px; }
        }
        """;

    // ------------------------------------------------------------------
    // A little JavaScript: hide the alert after 3 seconds and filter the table
    // ------------------------------------------------------------------
    private static final String JS = """
        (function () {
          // 1) Alert: fade out after 3 seconds, and clean ?msg=... from the address bar
          var alertBox = document.getElementById('alert');
          if (alertBox) {
            setTimeout(function () { alertBox.classList.add('hide'); }, 3000);
            setTimeout(function () { alertBox.style.display = 'none'; }, 3500);
            if (window.history && history.replaceState) { history.replaceState(null, '', '/'); }
          }

          // 2) Live search by name or ID (no page reload)
          var search = document.getElementById('search');
          var rows = document.querySelectorAll('#studentRows tr');
          var badge = document.getElementById('badge');
          var noMatch = document.getElementById('noMatch');
          if (!search || rows.length === 0) { return; }

          search.addEventListener('input', function () {
            var query = search.value.trim().toLowerCase();
            var shown = 0;
            rows.forEach(function (row) {
              var id = row.cells[0].textContent.toLowerCase();
              var name = row.querySelector('.name-text').textContent.toLowerCase();
              var match = query === '' || id.indexOf(query) !== -1 || name.indexOf(query) !== -1;
              row.hidden = !match;
              row.classList.remove('alt');
              if (match) {
                shown++;
                if (shown % 2 === 0) { row.classList.add('alt'); }   // keep zebra stripes after filtering
              }
            });
            var total = parseInt(badge.getAttribute('data-total'), 10);
            var word = total === 1 ? ' student' : ' students';
            badge.textContent = (shown === total) ? total + word : shown + ' of ' + total + word;
            noMatch.hidden = shown !== 0;
          });
        })();
        """;
}
