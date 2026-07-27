public class SchoolCredentials {
    public String login;
    public String password;
    public SchoolCredentials(String login, String password) {
        this.login = login;
        this.password = password;
    }
    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder("SchoolCredentials{");
        sb.append("login='").append(login).append('\'');
        sb.append(", password='").append(password).append('\'');
        sb.append('}');
        return sb.toString();
    }
}
