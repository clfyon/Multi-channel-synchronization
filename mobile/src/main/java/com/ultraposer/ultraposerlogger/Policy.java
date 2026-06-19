package com.ultraposer.ultraposerlogger;

import java.util.List;

public class Policy {
    private String id;
    private String description;
    private String controlSensor;
    private String operator;
    private List<Double> value;
    private String operation;

    // Getters and setters for Gson
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getControlSensor() {
        return controlSensor;
    }

    public void setControlSensor(String controlSensor) {
        this.controlSensor = controlSensor;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public List<Double> getValue() {
        return value;
    }

    public void setValue(List<Double> value) {
        this.value = value;
    }

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation;
    }
}