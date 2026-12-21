import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public final class ConsoleApp {
    private final University university = new University();

    public static void main(String[] args) throws IOException {
        var input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        var output = new PrintWriter(System.out, true, StandardCharsets.UTF_8);
        new ConsoleApp().run(input, output);
    }

    void run(BufferedReader input, PrintWriter output) throws IOException {
        output.println("Университетская информационная система");
        output.println("Команды: admin, faculty, institute, researcher, lecturer, affiliate,");
        output.println("         project, enroll, course, summary. Разделитель полей: |");
        String line;
        while ((line = input.readLine()) != null) {
            if (line.isBlank() || line.stripLeading().startsWith("#")) {
                continue;
            }
            if (System.console() == null) {
                output.println("> " + line);
            }
            try {
                output.println(execute(line));
            } catch (IllegalArgumentException | DateTimeParseException error) {
                output.println("Ошибка: " + error.getMessage());
            }
        }
    }

    String execute(String line) {
        String[] parts = line.split("\\|", -1);
        for (int i = 0; i < parts.length; i++) {
            parts[i] = parts[i].strip();
            if (parts[i].isEmpty()) {
                throw new IllegalArgumentException("Заполните все поля команды");
            }
        }
        switch (parts[0]) {
            case "admin" -> {
                expect(parts, 3);
                university.registerAdministrative(parts[1], parts[2], parts[3]);
            }
            case "faculty" -> {
                expect(parts, 4);
                university.addFaculty(parts[1], parts[2], parts[3], parts[4]);
            }
            case "institute" -> {
                expect(parts, 3);
                university.addInstitute(parts[1], parts[2], parts[3]);
            }
            case "researcher", "lecturer" -> {
                expect(parts, 5);
                university.registerResearcher(parts[1], parts[2], parts[3], parts[4],
                        parts[0].equals("lecturer"), parts[5]);
            }
            case "affiliate" -> {
                expect(parts, 2);
                university.affiliateResearcher(parts[1], parts[2]);
            }
            case "project" -> {
                expect(parts, 3);
                university.addProject(parts[1], LocalDate.parse(parts[2]), LocalDate.parse(parts[3]));
            }
            case "enroll" -> {
                expect(parts, 3);
                Participation item = university.enroll(parts[1], parts[2], Integer.parseInt(parts[3]));
                return "Участие зарегистрировано: " + item.hours() + " ч";
            }
            case "course" -> {
                expect(parts, 4);
                Course course = university.assignCourse(parts[1], Integer.parseInt(parts[2]),
                        parts[3], Double.parseDouble(parts[4]));
                return "Назначен курс №" + course.id();
            }
            case "summary" -> {
                expect(parts, 0);
                return university.summary();
            }
            default -> throw new IllegalArgumentException("Неизвестная команда: " + parts[0]);
        }
        return "Запись добавлена";
    }

    private static void expect(String[] parts, int count) {
        if (parts.length != count + 1) {
            throw new IllegalArgumentException("Команда " + parts[0] + " ожидает полей: " + count);
        }
    }
}
