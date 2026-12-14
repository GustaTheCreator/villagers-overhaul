package io.github.gustathecreator.villagersoverhaul.calendar;

import io.github.gustathecreator.villagersoverhaul.routine.DailyRoutine;

/** Minecraft days grouped into weeks, months and years. Pure; lengths come from {@link io.github.gustathecreator.villagersoverhaul.Settings}. */
public final class Calendar {
    private static final String[] MONTHS = {"Frostmoon", "Thawmoon", "Seedmoon", "Bloommoon", "Greenmoon", "Suncrest",
            "Highsun", "Harvestmoon", "Reapmoon", "Fallmoon", "Dimmoon", "Longnight"};

    /** All fields count from 1; {@code monthName} wraps if months-per-year exceeds the name list. */
    public record Date(int year, int month, int dayOfMonth, int dayOfWeek, String monthName) {
        @Override
        public String toString() {
            return "Day " + dayOfMonth + " of " + monthName + ", year " + year;
        }
    }

    private Calendar() {}

    public static Date at(long dayTime, int daysPerWeek, int daysPerMonth, int monthsPerYear) {
        long day = Math.floorDiv(dayTime, (long) DailyRoutine.DAY_LENGTH);
        long month = Math.floorDiv(day, (long) daysPerMonth);
        int dayOfMonth = (int) Math.floorMod(day, (long) daysPerMonth) + 1;
        int dayOfWeek = (int) Math.floorMod(day, (long) daysPerWeek) + 1;
        int monthOfYear = (int) Math.floorMod(month, (long) monthsPerYear);
        long year = Math.floorDiv(month, (long) monthsPerYear) + 1;
        return new Date((int) year, monthOfYear + 1, dayOfMonth, dayOfWeek, MONTHS[monthOfYear % MONTHS.length]);
    }
}
