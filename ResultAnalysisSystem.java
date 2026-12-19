import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

/**
 * ============================================================================
 *  RESULT ANALYSIS SYSTEM  (Console application, Core Java, JDK 17+)
 * ============================================================================
 *  Course    : Data Structures and Algorithms (B.Tech CSE - AI & ML)
 *  Features  : Add result, Search by name, Rank list, Topper & class average,
 *              Grade distribution, File persistence (results.txt).
 *
 *  HOW TO RUN
 *      javac ResultAnalysisSystem.java
 *      java ResultAnalysisSystem
 *
 *  DSA SUMMARY (n = number of students)
 *  ----------------------------------------------------------------------------
 *  ArrayList<Student>      : ordered storage of all results.  Add O(1) amortised.
 *  HashMap<String,Student> : name -> Student index.           Lookup O(1) average.
 *  Merge Sort (custom)     : rank list.                       O(n log n) time, O(n) space, stable.
 *  Linear Scan             : topper and class average.        O(n) time, O(1) space.
 *  LinkedHashMap<String,I> : grade-frequency table.           O(n) time, O(1) space (5 keys).
 *
 *  OOP SUMMARY
 *  ----------------------------------------------------------------------------
 *  Abstraction   : abstract class Person, interface GradeCalculator
 *  Inheritance   : Student extends Person
 *  Polymorphism  : describe() overridden in Student; GradeCalculator can be swapped
 *  Encapsulation : all fields private, defensive copy of marks[], no setters
 * ============================================================================
 */

// ============================================================================
//  ABSTRACTION  -  base class for any person stored in the system
// ============================================================================
abstract class Person {
    private final String name; // encapsulated: set once, never modified

    protected Person(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    /** Each subclass decides how it describes itself (runtime polymorphism). */
    public abstract String describe();

    @Override
    public String toString() {
        return describe();
    }
}

// ============================================================================
//  ABSTRACTION  -  grading rule is an interface so the policy can be replaced
// ============================================================================
interface GradeCalculator {
    String gradeFor(double percentage);
}

/**
 * The grading scheme required by the problem statement:
 * 90+ = A+, 75-89 = A, 60-74 = B, 40-59 = C, below 40 = F.
 * Time: O(1), Space: O(1).
 */
class StandardGradeCalculator implements GradeCalculator {
    @Override
    public String gradeFor(double percentage) {
        if (percentage >= 90) return "A+";
        if (percentage >= 75) return "A";
        if (percentage >= 60) return "B";
        if (percentage >= 40) return "C";
        return "F";
    }
}

// ============================================================================
//  INHERITANCE  -  Student IS-A Person.  Comparable gives the natural rank order
// ============================================================================
class Student extends Person implements Comparable<Student> {
    public static final int SUBJECT_COUNT = 3;
    public static final int MAX_MARKS = 100;
    public static final int MIN_MARKS = 0;

    private final int[] marks;       // fixed-size array: exactly 3 subjects
    private final int total;         // derived once in the constructor
    private final double percentage; // total / (3 * 100) * 100
    private final String grade;

    /**
     * Builds a Student and derives total, percentage and grade.
     * Time: O(1) (3 subjects), Space: O(1).
     */
    public Student(String name, int[] marks, GradeCalculator calculator) {
        super(name);
        if (marks == null || marks.length != SUBJECT_COUNT) {
            throw new IllegalArgumentException("Exactly " + SUBJECT_COUNT + " marks are required.");
        }
        int sum = 0;
        for (int m : marks) {
            if (!isValidMark(m)) {
                throw new IllegalArgumentException("Invalid marks. Enter marks between 0 and 100.");
            }
            sum += m;
        }
        this.marks = Arrays.copyOf(marks, marks.length); // defensive copy (encapsulation)
        this.total = sum;
        this.percentage = sum * 100.0 / (SUBJECT_COUNT * MAX_MARKS);
        this.grade = calculator.gradeFor(this.percentage);
    }

    public static boolean isValidMark(int m) {
        return m >= MIN_MARKS && m <= MAX_MARKS;
    }

    public int[] getMarks() {
        return Arrays.copyOf(marks, marks.length);
    }

    public int getTotal() {
        return total;
    }

    public double getPercentage() {
        return percentage;
    }

    public String getGrade() {
        return grade;
    }

    /** Percentage formatted to 1 decimal place, locale independent (80.0). */
    public String percentageText() {
        return String.format(Locale.US, "%.1f", percentage);
    }

    /** Format used by "Result added" and "Search" outputs. */
    @Override
    public String describe() {
        return getName() + " | Total: " + total + " | " + percentageText() + "% | Grade " + grade;
    }

    /**
     * Natural ordering = rank order: higher total first, ties broken by name A-Z.
     * Time: O(1) per comparison.
     */
    @Override
    public int compareTo(Student other) {
        int byTotal = Integer.compare(other.total, this.total); // descending
        if (byTotal != 0) return byTotal;
        return this.getName().compareToIgnoreCase(other.getName());
    }
}

// ============================================================================
//  ALGORITHM  -  Merge Sort (written by hand to show the algorithm explicitly)
// ============================================================================
final class MergeSorter {
    private MergeSorter() { }

    /**
     * Sorts students in place using top-down recursive Merge Sort.
     * Recurrence T(n) = 2T(n/2) + O(n)  =>  Time: O(n log n) in best, average
     * and worst case.  Space: O(n) auxiliary array.  Stable.
     * Why Merge Sort: guaranteed O(n log n) (unlike Quick Sort's O(n^2) worst
     * case) and stable, so equal students keep their entry order.
     */
    static void sort(Student[] a) {
        if (a.length < 2) return;
        Student[] aux = new Student[a.length];
        mergeSort(a, aux, 0, a.length - 1);
    }

    private static void mergeSort(Student[] a, Student[] aux, int lo, int hi) {
        if (lo >= hi) return;                 // base case: 0 or 1 element
        int mid = lo + (hi - lo) / 2;
        mergeSort(a, aux, lo, mid);           // sort left half  (recursion)
        mergeSort(a, aux, mid + 1, hi);       // sort right half (recursion)
        merge(a, aux, lo, mid, hi);           // combine two sorted halves
    }

    private static void merge(Student[] a, Student[] aux, int lo, int mid, int hi) {
        System.arraycopy(a, lo, aux, lo, hi - lo + 1);
        int i = lo, j = mid + 1;
        for (int k = lo; k <= hi; k++) {
            if (i > mid) a[k] = aux[j++];
            else if (j > hi) a[k] = aux[i++];
            else if (aux[j].compareTo(aux[i]) < 0) a[k] = aux[j++]; // strict < keeps stability
            else a[k] = aux[i++];
        }
    }
}

// ============================================================================
//  FILE HANDLING  -  results.txt  (one student per line:  name,m1,m2,m3)
// ============================================================================
class ResultRepository {
    private final Path file;
    private final GradeCalculator calculator;

    ResultRepository(String fileName, GradeCalculator calculator) {
        this.file = Paths.get(fileName);
        this.calculator = calculator;
    }

    /**
     * Reads every record from the file. Corrupt lines are skipped with a warning.
     * Time: O(n) for n lines, Space: O(n) for the returned list.
     */
    List<Student> load() {
        List<Student> students = new ArrayList<>();
        if (!Files.exists(file)) {
            return students; // first run: nothing saved yet
        }
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            int lineNo = 0;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (line.trim().isEmpty()) continue;
                try {
                    String[] p = line.split(",");
                    if (p.length != 1 + Student.SUBJECT_COUNT) {
                        throw new IllegalArgumentException("wrong number of fields");
                    }
                    int[] marks = new int[Student.SUBJECT_COUNT];
                    for (int i = 0; i < marks.length; i++) {
                        marks[i] = Integer.parseInt(p[i + 1].trim());
                    }
                    students.add(new Student(p[0].trim(), marks, calculator));
                } catch (IllegalArgumentException e) { // also covers NumberFormatException
                    System.out.println("Warning: skipped bad record on line " + lineNo + " of " + file);
                }
            }
        } catch (IOException e) {
            System.out.println("Error: could not read " + file + " (" + e.getMessage() + ")");
        }
        return students;
    }

    /**
     * Writes all records to a temporary file first and then replaces results.txt,
     * so a crash while saving can never leave a half-written data file.
     * Time: O(n), Space: O(1) extra.
     */
    boolean save(List<Student> students) {
        Path tmp = Paths.get(file.toString() + ".tmp");
        try (BufferedWriter w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            for (Student s : students) {
                int[] m = s.getMarks();
                w.write(s.getName() + "," + m[0] + "," + m[1] + "," + m[2]);
                w.newLine();
            }
        } catch (IOException e) {
            System.out.println("Error: could not save data (" + e.getMessage() + ")");
            return false;
        }
        try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            System.out.println("Error: could not save data (" + e.getMessage() + ")");
            return false;
        }
    }
}

// ============================================================================
//  CORE LOGIC  -  owns the ArrayList and the HashMap
// ============================================================================
class ResultManager {
    // ArrayList keeps insertion order and gives O(1) indexed access / iteration.
    private final List<Student> students = new ArrayList<>();
    // HashMap index: lower-case name -> Student, for O(1) average search and
    // O(1) duplicate detection. Space: O(n).
    private final Map<String, Student> nameIndex = new HashMap<>();
    private final GradeCalculator calculator;

    ResultManager(GradeCalculator calculator) {
        this.calculator = calculator;
    }

    GradeCalculator getCalculator() {
        return calculator;
    }

    private static String key(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    /** Bulk load at start-up. Duplicates in the file are ignored. O(n). */
    void loadAll(List<Student> loaded) {
        for (Student s : loaded) {
            add(s);
        }
    }

    /**
     * Adds a student.  Returns false if the name already exists.
     * Time: O(1) average (HashMap check + ArrayList append), Space: O(1).
     */
    boolean add(Student s) {
        String k = key(s.getName());
        if (nameIndex.containsKey(k)) {
            return false;
        }
        students.add(s);
        nameIndex.put(k, s);
        return true;
    }

    /** Search by name (case-insensitive).  Time: O(1) average, Space: O(1). */
    Student search(String name) {
        return nameIndex.get(key(name));
    }

    int size() {
        return students.size();
    }

    boolean isEmpty() {
        return students.isEmpty();
    }

    /** Read-only view for saving to file. */
    List<Student> getAll() {
        return new ArrayList<>(students);
    }

    /**
     * Returns the students ordered by rank (total marks, highest first).
     * A copy is sorted so the original entry order in the ArrayList is preserved.
     * Time: O(n log n), Space: O(n).
     */
    List<Student> getRankList() {
        Student[] copy = students.toArray(new Student[0]);
        MergeSorter.sort(copy);
        return new ArrayList<>(Arrays.asList(copy));
    }

    /**
     * Finds every student that has the highest total (ties are all toppers).
     * Single linear pass: Time O(n), Space O(1) besides the result list.
     */
    List<Student> findToppers() {
        List<Student> toppers = new ArrayList<>();
        int best = -1;
        for (Student s : students) {
            if (s.getTotal() > best) {
                best = s.getTotal();
                toppers.clear();
                toppers.add(s);
            } else if (s.getTotal() == best) {
                toppers.add(s);
            }
        }
        return toppers;
    }

    /** Class average of percentages.  Time: O(n), Space: O(1). */
    double classAverage() {
        if (students.isEmpty()) return 0.0;
        double sum = 0;
        for (Student s : students) {
            sum += s.getPercentage();
        }
        return sum / students.size();
    }

    /**
     * Grade -> number of students.  LinkedHashMap keeps A+, A, B, C, F order.
     * Time: O(n), Space: O(1) (only 5 keys).
     */
    Map<String, Integer> gradeDistribution() {
        Map<String, Integer> dist = new LinkedHashMap<>();
        for (String g : new String[] {"A+", "A", "B", "C", "F"}) {
            dist.put(g, 0);
        }
        for (Student s : students) {
            dist.merge(s.getGrade(), 1, Integer::sum);
        }
        return dist;
    }
}

// ============================================================================
//  USER INTERFACE  -  menu driven, Scanner based, with full input validation
// ============================================================================
class ConsoleUI {
    private final Scanner in;
    private final ResultManager manager;
    private final ResultRepository repository;

    ConsoleUI(Scanner in, ResultManager manager, ResultRepository repository) {
        this.in = in;
        this.manager = manager;
        this.repository = repository;
    }

    void run() {
        System.out.println("==============================================");
        System.out.println("        RESULT ANALYSIS SYSTEM");
        System.out.println("==============================================");
        boolean running = true;
        while (running) {
            printMenu();
            String choice = readLine("Enter your choice: ");
            if (choice == null) { // input stream ended (Ctrl+D / piped input)
                System.out.println();
                running = false;
                continue;
            }
            switch (choice.trim()) {
                case "1": addResult(); break;
                case "2": searchByName(); break;
                case "3": showRankList(); break;
                case "4": showTopperAndAverage(); break;
                case "5": showGradeDistribution(); break;
                case "6": running = false; break;
                default: System.out.println("Invalid choice. Please enter a number from 1 to 6.");
            }
        }
        boolean saved = repository.save(manager.getAll());
        System.out.println(saved
                ? "Data saved to results.txt (" + manager.size() + " record(s)). Goodbye!"
                : "Exiting without saving. Goodbye!");
    }

    private void printMenu() {
        System.out.println();
        System.out.println("----------------- MENU -----------------");
        System.out.println("1. Add result");
        System.out.println("2. Search by name");
        System.out.println("3. Rank list");
        System.out.println("4. Topper & class average");
        System.out.println("5. Grade distribution");
        System.out.println("6. Save & Exit");
        System.out.println("----------------------------------------");
    }

    /** Prints a prompt and returns the next line, or null if input has ended. */
    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!in.hasNextLine()) return null;
        return in.nextLine();
    }

    private void addResult() {
        String name = readLine("Name: ");
        if (name == null) return;
        name = name.trim().replaceAll("\\s+", " ");
        // Letters, spaces, dot, apostrophe, hyphen only: this also guarantees that
        // the name can never contain the comma used as file delimiter.
        if (!name.matches("[A-Za-z][A-Za-z .'-]*")) {
            System.out.println("Invalid name. Use letters only (spaces, '.', '-' allowed).");
            return;
        }
        if (manager.search(name) != null) {
            System.out.println("A result for '" + name + "' already exists. Names must be unique.");
            return;
        }
        String line = readLine("Marks (3 subjects, e.g. 80, 90, 70): ");
        if (line == null) return;

        String[] parts = line.trim().split("[,\\s]+");
        if (parts.length != Student.SUBJECT_COUNT) {
            System.out.println("Invalid input. Please enter exactly 3 marks.");
            return;
        }
        int[] marks = new int[Student.SUBJECT_COUNT];
        for (int i = 0; i < marks.length; i++) {
            try {
                marks[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Marks must be whole numbers.");
                return;
            }
            if (!Student.isValidMark(marks[i])) {
                System.out.println("Invalid marks. Enter marks between 0 and 100.");
                return;
            }
        }
        Student s = new Student(name, marks, manager.getCalculator());
        manager.add(s);
        System.out.println("Result added. " + s.describe());
    }

    private void searchByName() {
        String name = readLine("Enter name to search: ");
        if (name == null) return;
        if (name.trim().isEmpty()) {
            System.out.println("Name cannot be empty.");
            return;
        }
        Student s = manager.search(name);
        System.out.println(s == null ? "No result found for '" + name.trim() + "'." : s.describe());
    }

    private void showRankList() {
        if (manager.isEmpty()) {
            System.out.println("No results available.");
            return;
        }
        System.out.println("---------------- RANK LIST ----------------");
        int rank = 0;
        int position = 0;
        int previousTotal = -1;
        for (Student s : manager.getRankList()) {
            position++;
            if (s.getTotal() != previousTotal) { // equal totals share the same rank
                rank = position;
                previousTotal = s.getTotal();
            }
            System.out.println(rank + ". " + s.getName() + " | " + s.getTotal() + " | " + s.percentageText() + "%");
        }
    }

    private void showTopperAndAverage() {
        if (manager.isEmpty()) {
            System.out.println("No results available.");
            return;
        }
        List<Student> toppers = manager.findToppers();
        StringBuilder sb = new StringBuilder("Topper: ");
        for (int i = 0; i < toppers.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(toppers.get(i).getName()).append(" (").append(toppers.get(i).getTotal()).append(")");
        }
        System.out.println(sb);
        System.out.println(String.format(Locale.US, "Class average: %.1f%%", manager.classAverage()));
    }

    private void showGradeDistribution() {
        if (manager.isEmpty()) {
            System.out.println("No results available.");
            return;
        }
        System.out.println("------------- GRADE DISTRIBUTION -------------");
        for (Map.Entry<String, Integer> e : manager.gradeDistribution().entrySet()) {
            System.out.println("Grade " + e.getKey() + " : " + e.getValue());
        }
    }
}

// ============================================================================
//  MAIN CLASS
// ============================================================================
public class ResultAnalysisSystem {
    private static final String DATA_FILE = "results.txt";

    public static void main(String[] args) {
        GradeCalculator calculator = new StandardGradeCalculator();
        ResultRepository repository = new ResultRepository(DATA_FILE, calculator);
        ResultManager manager = new ResultManager(calculator);

        // Requirement 5: load data from the file at start
        manager.loadAll(repository.load());
        if (!manager.isEmpty()) {
            System.out.println(manager.size() + " record(s) loaded from " + DATA_FILE + ".");
        }

        try (Scanner scanner = new Scanner(System.in)) {
            new ConsoleUI(scanner, manager, repository).run();
        }
    }
}
