package com.fairqueue.identity.application;

public class ApiProblem extends RuntimeException {
    private final String code;
    private final int status;
    public ApiProblem(String code, int status, String message) { super(message); this.code = code; this.status = status; }
    public String code() { return code; }
    public int status() { return status; }
    public static ApiProblem notFound(String message) { return new ApiProblem("not_found", 404, message); }
    public static ApiProblem forbidden() { return new ApiProblem("forbidden", 403, "You do not have access to this organization."); }
    public static ApiProblem conflict(String message) { return new ApiProblem("conflict", 409, message); }
}
