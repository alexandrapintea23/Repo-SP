package com.example.eventcraft.command;

@FunctionalInterface
public interface Command<T> {
    T execute();
}
