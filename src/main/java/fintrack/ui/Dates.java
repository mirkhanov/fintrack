package fintrack.ui;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

/** Converts between java.util.Date (used by JSpinner) and LocalDate (used by the model). */
final class Dates {

    private Dates() {
    }

    static LocalDate toLocalDate(Date date) {
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    static Date toDate(LocalDate date) {
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
