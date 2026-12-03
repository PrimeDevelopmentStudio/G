package com.brevo.mobile.game.ui.calendar;

public class CalendarDTO {

    public boolean isActive;
    public boolean canClaim;
    public long timeLeft;

    public Day[] days;

    public static class Day {
        public int day;
        public boolean claimed;
        public boolean available;
    }
}