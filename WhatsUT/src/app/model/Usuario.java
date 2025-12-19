package app.model;

public class Usuario {
    private final String nome;
    private final String hashSenha;
    private boolean online;

    public Usuario(String nome, String hashSenha) {
        this.nome = nome;
        this.hashSenha = hashSenha;
        this.online = false;
    }

    public String getNome() { return nome; }
    public String getHashSenha() { return hashSenha; }
    public boolean isOnline() { return online; }
    public void setOnline(boolean online) { this.online = online; }

    @Override
    public String toString() {
        return nome + (online ? " (online)" : "");
    }
}
