package com.example.demo.interpo;

public class JavaUser {
    private String name;

    public JavaUser(String name) {
        this.name = name;
    }

    public String getName() {
        return name; // null 일 수 있음.
    }
}
