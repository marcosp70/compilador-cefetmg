package br.cefetmg.compilador.semantic;

public enum Type {
    INT("int"), FLOAT("float"), CHAR("char"), BOOL("lógico"), TEXT("literal");
    private final String display;
    Type(String display) { this.display = display; }
    public boolean numeric() { return this == INT || this == FLOAT; }
    @Override public String toString() { return display; }
}
