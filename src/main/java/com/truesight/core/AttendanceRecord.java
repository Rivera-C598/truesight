package com.truesight.core;

import java.time.LocalDate;
import java.time.LocalTime;

public class AttendanceRecord {
    private int id;
    private int userId;
    private LocalDate date;
    private LocalTime timeIn;
    private LocalTime timeOut;
    // We can add AM/PM specific fields if needed, but for now let's keep it simple or match the DTR format
    // The DTR image shows AM Arrival/Departure and PM Arrival/Departure.
    // Let's support that structure.
    
    private LocalTime amArrival;
    private LocalTime amDeparture;
    private LocalTime pmArrival;
    private LocalTime pmDeparture;

    public AttendanceRecord(LocalDate date, LocalTime amArrival, LocalTime amDeparture, LocalTime pmArrival, LocalTime pmDeparture) {
        this.date = date;
        this.amArrival = amArrival;
        this.amDeparture = amDeparture;
        this.pmArrival = pmArrival;
        this.pmDeparture = pmDeparture;
    }

    // Getters and Setters
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public LocalTime getAmArrival() { return amArrival; }
    public void setAmArrival(LocalTime amArrival) { this.amArrival = amArrival; }

    public LocalTime getAmDeparture() { return amDeparture; }
    public void setAmDeparture(LocalTime amDeparture) { this.amDeparture = amDeparture; }

    public LocalTime getPmArrival() { return pmArrival; }
    public void setPmArrival(LocalTime pmArrival) { this.pmArrival = pmArrival; }

    public LocalTime getPmDeparture() { return pmDeparture; }
    public void setPmDeparture(LocalTime pmDeparture) { this.pmDeparture = pmDeparture; }
}
