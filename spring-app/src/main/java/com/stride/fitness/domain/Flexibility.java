package com.stride.fitness.domain;

public abstract class Flexibility implements Fitness {

    @Override
    public String description() {
        return "Flexibility is uncomfortable and it takes time, so people don't like to do it";
    }
}