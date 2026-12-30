package com.shubh.pianotrainer.core;

import java.util.List;

public final class Lesson {
    public final int day;
    public final String title;
    public final String goal;
    public final List<String> newSkills;
    public final List<Exercise> exercises;

    public Lesson(int day, String title, String goal, List<String> newSkills, List<Exercise> exercises) {
        this.day = day;
        this.title = title;
        this.goal = goal;
        this.newSkills = newSkills;
        this.exercises = exercises;
    }
}
