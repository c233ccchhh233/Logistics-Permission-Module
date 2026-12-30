package com.example.logistics.dto.log;

public class LogLevelRequest {
    private String logger;
    private String level;

    public LogLevelRequest() {
    }

    public String getLogger() {
        return logger;
    }

    public void setLogger(String logger) {
        this.logger = logger;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }
}

