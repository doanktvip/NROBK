package nro.db;

public record AccountRecord(
        int id,
        String username,
        String password,
        boolean banned,
        int isAdmin,
        int active,
        int hongNgoc,
        int serverLogin,
        int vnd
) {
    public boolean isActivated() {
        return active == 1;
    }
}
