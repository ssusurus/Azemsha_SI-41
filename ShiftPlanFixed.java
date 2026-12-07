import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ShiftPlanFixed {

    static final double MAX_HOURS_PER_SHIFT = 10.0;
    static final double HOURS_EPS = 1e-9;
    static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    public static void main(String[] args) {
        List<Brigade> brigades = new ArrayList<>();
        brigades.add(new Brigade("Иванов", 11.0, true));
        brigades.add(new Brigade("Петров", 0.0, true));
        brigades.add(new Brigade("Сидоров", 4.5, false));
        brigades.add(new Brigade("Козлов", 8.0, true));

        // Характеризующий тест: Иванов (11 ч) и Сидоров (не допущен) отсеиваются,
        // остаются Петров и Козлов — именно эту строку вернул бы исходный код
        check("характеризующий: Петров; Козлов; ",
                "Петров; Козлов; ".equals(safeMake(brigades, 2)));

        // Проверяем содержательно: вошли Петров и Козлов, не вошли Иванов и Сидоров.
        // Через split(";") проверять нельзя: после последней фамилии тоже стоит '; ',
        // поэтому split даёт 3 куска, а не 2.
        String plan = safeMake(brigades, 2);
        check("фильтр недопустимых: 2 бригады",
                plan.contains("Петров") && plan.contains("Козлов")
                        && !plan.contains("Иванов") && !plan.contains("Сидоров"));

        check("нехватка бригад -> IllegalStateException",
                throwsType(() -> safeMake(brigades, 5), IllegalStateException.class));

        check("need < 0 -> IllegalArgumentException",
                throwsType(() -> safeMake(brigades, -1), IllegalArgumentException.class));

        check("null-список -> IllegalArgumentException",
                throwsType(() -> safeMake(null, 1), IllegalArgumentException.class));

        check("граница 10.0 проходит фильтр",
                new Brigade("Граничный", 10.0, true).eligible());
    }

    static String safeMake(List<Brigade> brigades, int need) {
        try {
            return make(brigades, need);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    static String make(List<Brigade> brigades, int need) throws IOException {
        if (brigades == null) throw new IllegalArgumentException("Список бригад не может быть null");
        if (need < 0) throw new IllegalArgumentException("need не может быть отрицательным: " + need);

        List<Brigade> eligible = new ArrayList<>();
        for (Brigade b : brigades) {
            if (b.eligible()) eligible.add(b);
        }
        if (eligible.size() < need) {
            throw new IllegalStateException(
                    "Не хватает бригад: нужно " + need + ", доступно " + eligible.size());
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < need; i++) {
            sb.append(eligible.get(i).lastName()).append("; ");
        }
        String result = sb.toString();

        try (Writer w = Files.newBufferedWriter(Path.of("наряд.txt"))) {
            w.write(result);
        } catch (IOException e) {
            throw new IOException("Не удалось записать наряд", e);
        }

        String entry = DATE_FORMAT.format(LocalDate.now()) + " наряд сформирован";
        System.out.println("Журнал: " + entry);
        return result;
    }

    static void check(String name, boolean ok) {
        System.out.println((ok ? "[OK] " : "[FAIL] ") + name);
        if (!ok) throw new AssertionError("Проверка не пройдена: " + name);
    }

    static boolean throwsType(Runnable r, Class<? extends Throwable> type) {
        try { r.run(); return false; }
        catch (Throwable t) { return type.isInstance(t); }
    }
}

class Brigade {
    private final String lastName;
    private final double hoursPerShift;
    private final boolean admitted;

    Brigade(String lastName, double hoursPerShift, boolean admitted) {
        this.lastName = lastName;
        this.hoursPerShift = hoursPerShift;
        this.admitted = admitted;
    }

    String lastName() { return lastName; }

    boolean eligible() {
        return admitted && hoursPerShift <= ShiftPlanFixed.MAX_HOURS_PER_SHIFT + ShiftPlanFixed.HOURS_EPS;
    }
}
