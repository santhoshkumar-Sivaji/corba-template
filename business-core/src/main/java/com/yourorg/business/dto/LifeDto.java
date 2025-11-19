package com.yourorg.business.dto;

import java.io.Serializable;
import java.util.Objects;

/**
 * CORBA-free DTO for Life information.
 * Used by business layer - no CORBA types allowed.
 */
public class LifeDto implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    private String id;
    private String name;
    private Integer age;
    private Boolean active;
    
    public LifeDto() {
    }
    
    public LifeDto(String id, String name, Integer age, Boolean active) {
        this.id = id;
        this.name = name;
        this.age = age;
        this.active = active;
    }
    
    // Getters and Setters
    
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public Integer getAge() {
        return age;
    }
    
    public void setAge(Integer age) {
        this.age = age;
    }
    
    public Boolean getActive() {
        return active;
    }
    
    public void setActive(Boolean active) {
        this.active = active;
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LifeDto lifeDto = (LifeDto) o;
        return Objects.equals(id, lifeDto.id);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
    
    @Override
    public String toString() {
        return "LifeDto{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", age=" + age +
                ", active=" + active +
                '}';
    }
}
