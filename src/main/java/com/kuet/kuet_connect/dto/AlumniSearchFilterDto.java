package com.kuet.kuet_connect.dto;

public class AlumniSearchFilterDto {
    private String name;
    private String department;
    private Integer passingYear;
    private String company;
    private Boolean verifiedOnly;

    public AlumniSearchFilterDto() {}

    public AlumniSearchFilterDto(String name, String department, Integer passingYear, String company, Boolean verifiedOnly) {
        this.name = name;
        this.department = department;
        this.passingYear = passingYear;
        this.company = company;
        this.verifiedOnly = verifiedOnly;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public Integer getPassingYear() { return passingYear; }
    public void setPassingYear(Integer passingYear) { this.passingYear = passingYear; }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }
    public Boolean getVerifiedOnly() { return verifiedOnly; }
    public void setVerifiedOnly(Boolean verifiedOnly) { this.verifiedOnly = verifiedOnly; }
}
