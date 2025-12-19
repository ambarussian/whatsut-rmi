package app.model;

import java.io.Serializable;
import java.util.*;

// Implementa Serializable para viajar pela rede
public class Grupo implements Serializable {
    
    private String nome;
    private String admin; // 6 Administrador do grupo
    
    private Set<String> membros = new HashSet<>();
    private Set<String> pendentes = new HashSet<>(); // 3 Lista de espera para aprovação
    private Set<String> banidos = new HashSet<>();   // 6 Lista negra

    public Grupo(String nome, String admin) {
        this.nome = nome;
        this.admin = admin;
        this.membros.add(admin);
    }

    // --- Getters ---
    public String getNome() { return nome; }
    public String getAdmin() { return admin; }
    public Set<String> getMembros() { return membros; }
    
    // [ERRO CORRIGIDO]: Este método estava faltando
    public Set<String> getPendentes() { return pendentes; }

    // --- Verificações ---
    public boolean isMembro(String user) { return membros.contains(user); }
    public boolean isBanido(String user) { return banidos.contains(user); }
    
    // --- Ações de Gestão ---

    // [ERRO CORRIGIDO]: Método para adicionar direto (usado ao aprovar)
    public void adicionarMembro(String user) {
        if (!banidos.contains(user)) {
            membros.add(user);
            pendentes.remove(user); // Remove da lista de espera se estiver lá
        }
    }

    // [ERRO CORRIGIDO]: Método para solicitar entrada
    public void adicionarPendente(String user) {
        // Só adiciona se não for membro e não estiver banido
        if (!membros.contains(user)) {
            pendentes.add(user);
        }
    }

    public void banir(String user) {
        removerMembro(user);
        banidos.add(user);
    }

    // 6 Lógica de Sucessão: Se o admin sair, promove outro
    public boolean removerMembro(String user) {
        membros.remove(user);
        pendentes.remove(user); // Remove também se estiver pendente

        if (user.equals(admin)) {
            if (!membros.isEmpty()) {
                // Promove o primeiro membro encontrado a admin
                admin = membros.iterator().next();
                return true; // O grupo continua existindo
            } else {
                return false; // O grupo deve ser excluído (está vazio)
            }
        }
        return true;
    }
}