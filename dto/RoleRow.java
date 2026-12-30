package com.example.logistics.dto.system;

public class RoleRow {
    private Long id;
    private String name;
    private String code;
    private Boolean builtIn;

    public RoleRow() {
    }

    public RoleRow(Long id, String name, String code, Boolean builtIn) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.builtIn = builtIn;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public Boolean getBuiltIn() {
        return builtIn;
    }

    public void setBuiltIn(Boolean builtIn) {
        this.builtIn = builtIn;
    }
}

