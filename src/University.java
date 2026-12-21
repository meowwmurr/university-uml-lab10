import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class University {
    private final Map<String, Employee> employees = new LinkedHashMap<>();
    private final Map<String, Faculty> faculties = new LinkedHashMap<>();
    private final Map<String, Institute> institutes = new LinkedHashMap<>();
    private final Map<ResearchAssociate, Set<Institute>> affiliations = new LinkedHashMap<>();
    private final Map<String, Project> projects = new LinkedHashMap<>();
    private final List<Participation> participations = new ArrayList<>();
    private final Map<Integer, Course> courses = new LinkedHashMap<>();

    void registerAdministrative(String ssNo, String name, String email) {
        register(new AdministrativeEmployee(ssNo, name, email));
    }

    void registerResearcher(String ssNo, String name, String email, String field,
                            boolean teaches, String instituteName) {
        Institute institute = require(institutes, instituteName, "Кафедра");
        if (field.isBlank()) {
            throw new IllegalArgumentException("Укажите область исследований");
        }
        ResearchAssociate researcher = teaches
                ? new Lecturer(ssNo, name, email, field)
                : new ResearchAssociate(ssNo, name, email, field);
        register(researcher);
        affiliations.put(researcher, new LinkedHashSet<>(Set.of(institute)));
    }

    private void register(Employee employee) {
        if (employee.ssNo.isBlank() || employee.name.isBlank() || !employee.email.contains("@")) {
            throw new IllegalArgumentException("Укажите соцкод, имя и электронную почту сотрудника");
        }
        insert(employees, employee.ssNo, employee, "Соцкод");
    }

    void addFaculty(String name, String deanCode, String firstInstitute, String address) {
        Employee dean = require(employees, deanCode, "Сотрудник");
        if (faculties.containsKey(name) || institutes.containsKey(firstInstitute)) {
            throw new IllegalArgumentException("Факультет или кафедра с таким названием уже есть");
        }
        Faculty faculty = new Faculty(name, dean);
        faculties.put(name, faculty);
        institutes.put(firstInstitute, new Institute(firstInstitute, address, faculty));
    }

    void addInstitute(String name, String address, String facultyName) {
        Faculty faculty = require(faculties, facultyName, "Факультет");
        insert(institutes, name, new Institute(name, address, faculty), "Кафедра");
    }

    void affiliateResearcher(String ssNo, String instituteName) {
        ResearchAssociate researcher = researcher(ssNo);
        Institute institute = require(institutes, instituteName, "Кафедра");
        if (!affiliations.get(researcher).add(institute)) {
            throw new IllegalArgumentException("Сотрудник уже прикреплён к этой кафедре");
        }
    }

    private ResearchAssociate researcher(String ssNo) {
        Employee employee = require(employees, ssNo, "Сотрудник");
        if (employee instanceof ResearchAssociate researcher) {
            return researcher;
        }
        throw new IllegalArgumentException("Сотрудник не относится к научному составу");
    }

    void addProject(String name, LocalDate start, LocalDate end) {
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("Дата завершения раньше даты начала");
        }
        insert(projects, name, new Project(name, start, end), "Проект");
    }

    Participation enroll(String ssNo, String projectName, int hours) {
        ResearchAssociate researcher = researcher(ssNo);
        Project project = require(projects, projectName, "Проект");
        if (hours <= 0) {
            throw new IllegalArgumentException("Количество часов должно быть положительным");
        }
        for (Participation item : participations) {
            if (item.researcher() == researcher && item.project() == project) {
                throw new IllegalArgumentException("Участие в проекте уже зарегистрировано");
            }
        }
        Participation item = new Participation(researcher, project, hours);
        participations.add(item);
        return item;
    }

    Course assignCourse(String ssNo, int id, String name, double weeklyHours) {
        Employee employee = require(employees, ssNo, "Сотрудник");
        if (!(employee instanceof Lecturer lecturer)) {
            throw new IllegalArgumentException("Курс можно назначить только преподавателю");
        }
        if (id <= 0 || !Double.isFinite(weeklyHours) || weeklyHours <= 0) {
            throw new IllegalArgumentException("Номер курса и часы в неделю должны быть положительными");
        }
        Course course = new Course(id, name, weeklyHours, lecturer);
        insert(courses, id, course, "Номер курса");
        return course;
    }

    int employeeCount() {
        return employees.size();
    }

    String summary() {
        StringBuilder report = new StringBuilder("Всего сотрудников: " + employeeCount() + "\n");
        for (Faculty faculty : faculties.values()) {
            report.append("Факультет: ").append(faculty.name())
                    .append(" | декан: ").append(faculty.dean().name).append('\n');
            for (Institute institute : institutes.values()) {
                if (institute.faculty() == faculty) {
                    report.append("  Кафедра: ").append(institute.name())
                            .append(" | ").append(institute.address()).append('\n');
                }
            }
        }
        for (var entry : affiliations.entrySet()) {
            ResearchAssociate person = entry.getKey();
            report.append("Исследователь: ").append(person.name).append(" | ")
                    .append(person.fieldOfStudy).append(" | ")
                    .append(String.join(", ", entry.getValue().stream().map(Institute::name).toList()))
                    .append('\n');
        }
        for (Project project : projects.values()) {
            report.append("Проект: ").append(project.name()).append(" | ")
                    .append(project.start()).append(" — ").append(project.end()).append('\n');
            for (Participation item : participations) {
                if (item.project() == project) {
                    report.append("  ").append(item.researcher().name).append(" | ")
                            .append(item.hours()).append(" ч\n");
                }
            }
        }
        for (Course course : courses.values()) {
            report.append("Курс №").append(course.id()).append(": ").append(course.name())
                    .append(" | ").append(course.lecturer().name).append(" | ")
                    .append(course.weeklyHours()).append(" ч/нед.\n");
        }
        return report.toString().stripTrailing();
    }

    private static <K, V> V require(Map<K, V> map, K key, String title) {
        V value = map.get(key);
        if (value == null) {
            throw new IllegalArgumentException(title + " не найден(а): " + key);
        }
        return value;
    }

    private static <K, V> void insert(Map<K, V> map, K key, V value, String title) {
        if (map.putIfAbsent(key, value) != null) {
            throw new IllegalArgumentException(title + " уже используется: " + key);
        }
    }
}
