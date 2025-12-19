package app.server;

import app.model.Grupo;
import app.rmi.*;
import app.util.SecurityUtil; 
import java.awt.BorderLayout;
import java.rmi.Naming;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.*;

public class Server extends UnicastRemoteObject implements IChatServer {

    private Map<String, IChatClient> clientes = new ConcurrentHashMap<>();
    private Map<String, Grupo> grupos = new ConcurrentHashMap<>();
    private Map<String, String> bancoDados = new HashMap<>();

    // UI Server
    private JFrame janelaServer;
    private JTextArea logArea;

    public Server() throws RemoteException {
        super();
        iniciarInterfaceGrafica();
        bancoDados.put("admin", SecurityUtil.generateSaltedHash("admin"));
        log("Servidor Online!! :D");
    }

    private void iniciarInterfaceGrafica() {
        try { UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel"); } catch(Exception e){}
        janelaServer = new JFrame("WhatsUT - Server Monitor");
        janelaServer.setSize(600, 400);
        janelaServer.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        logArea = new JTextArea(); logArea.setEditable(false);
        janelaServer.add(new JScrollPane(logArea), BorderLayout.CENTER);
        logArea.setBackground(new java.awt.Color(255, 229, 242));
        logArea.setFont(new java.awt.Font("Consolas", java.awt.Font.PLAIN, 16));
        janelaServer.setVisible(true);
    }
    
    private void log(String texto) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(new java.text.SimpleDateFormat("HH:mm:ss").format(new Date()) + " > " + texto + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    public static void main(String[] args) {
        try {
            LocateRegistry.createRegistry(1099);
            Naming.rebind("WhatsUTService", new Server());
        } catch (Exception e) { e.printStackTrace(); }
    }

    // --- MÉTODOS RMI ---

    @Override
    public boolean registrar(String nome, String senha) throws RemoteException {
        if (bancoDados.containsKey(nome)) return false;
        bancoDados.put(nome, SecurityUtil.generateSaltedHash(senha));
        log("Novo usuário: " + nome);
        return true;
    }

    @Override
    public synchronized boolean login(String nome, String senha, IChatClient cliente) throws RemoteException {
        if (!bancoDados.containsKey(nome) || clientes.containsKey(nome)) return false;
        if (SecurityUtil.verifyPassword(senha, bancoDados.get(nome))) {
            clientes.put(nome, cliente);
            log(nome + " entrou.");
            notificarTodos(); // Atualiza lista global
            return true;
        }
        return false;
    }

    @Override
    public void logoff(String nome) throws RemoteException {
        clientes.remove(nome);
        log(nome + " saiu.");
        notificarTodos();
    }

    @Override 
    public void enviarMensagemPrivada(String r, String d, String m) throws RemoteException {
        IChatClient c = clientes.get(d);
        if (c != null) c.receberMsg("(PVT) " + r + ": " + m);
    }

    @Override
    public void enviarArquivo(String r, String d, String n, byte[] b) throws RemoteException {
        IChatClient c = clientes.get(d);
        if (c != null) {
            log("Arquivo: " + r + " -> " + d);
            c.receberArquivo(r, n, b);
        }
    }

    @Override
    public void criarGrupo(String nome, String criador) throws RemoteException {
        if (!grupos.containsKey(nome)) {
            grupos.put(nome, new Grupo(nome, criador));
            log("Grupo criado: " + nome);
            notificarTodos(); 
        }
    }

    @Override
    public String solicitarEntradaGrupo(String nome, String usuario) throws RemoteException {
        Grupo g = grupos.get(nome);
        if (g == null) return "Erro";
    
        // Usuário banido -> não entra automaticamente, mas pode ficar pendente
        if (g.isBanido(usuario)) {
            g.adicionarPendente(usuario);
            return "Pendente";
        }
    
        // Já é membro
        if (g.isMembro(usuario)) return "Membro";
    
        // Se o próprio admin pediu para entrar, já aprova automaticamente
        if (g.getAdmin().equals(usuario)) {
            g.adicionarMembro(usuario);
            forcarAtualizacaoMembros(nome);
            return "Aprovado";
        }
    
        // Demais casos: vira pendente e notifica o admin
        g.adicionarPendente(usuario);
    
        IChatClient admin = clientes.get(g.getAdmin());
        if (admin != null) {
            admin.receberMsg("SISTEMA: Solicitação de entrada de " + usuario + " no grupo " + nome);
        }
    
        return "Pendente";
    }    

    // Aprovar Entrada
    @Override
    public void aprovarEntrada(String grupo, String admin, String user) throws RemoteException {
        Grupo g = grupos.get(grupo);
        if (g != null && g.getAdmin().equals(admin)) {
    
            g.adicionarMembro(user);
            log("Grupo " + grupo + ": " + user + " aprovado.");
    
            msgGrupo(grupo, "SISTEMA", user + " entrou no grupo.");
    
            forcarAtualizacaoMembros(grupo);
    
            IChatClient c = clientes.get(user);
            if (c != null)
                c.receberMsg("SISTEMA: Aprovado no grupo " + grupo);
    
            // Remove o pedido de entrada
            g.getPendentes().remove(user);
        }
    }    

    // Remover / Banir
    @Override
    public void removerDoGrupo(String grupo, String solicitante, String usuarioAlvo) throws RemoteException {
        Grupo g = grupos.get(grupo);
        if (g != null && g.getAdmin().equals(solicitante)) {
            g.banir(usuarioAlvo);
            log("BAN: " + usuarioAlvo + " de " + grupo);
            
            // Notifica o grupo (mensagem de sistema) para todos os membros -> as vezes n mostra
            msgGrupo(grupo, "SISTEMA", usuarioAlvo + " banido.");
            
            // Força todos a atualizarem a lista visual (para quem estiver vendo o grupo)
            forcarAtualizacaoMembros(grupo);
            
            // Notifica o banido com mensagem específica
            IChatClient banido = clientes.get(usuarioAlvo);
            if (banido != null) {
                try { banido.receberMsg("###BANIDO###:" + grupo); } catch(Exception e){}
            }
        }
    }

    private void forcarAtualizacaoMembros(String grupo) {
        Grupo g = grupos.get(grupo);
        if (g == null) return;

        // Notifica TODOS os clientes conectados com o comando especial.
        for (IChatClient c : clientes.values()) {
            try {
                c.receberMsg("###UPDATE_MEMBERS###:" + grupo);
            } catch (Exception e) { /* ignora clientes off */ }
        }
    }

    @Override
    public synchronized void msgGrupo(String grupo, String remetente, String msg) throws RemoteException {
        Grupo g = grupos.get(grupo);
        if (g != null && g.isMembro(remetente)) {
            List<String> snapshot = new ArrayList<>(g.getMembros());
            log("MSG GRUPO [" + grupo + "] " + remetente + ": " + msg);
            for (String membro : snapshot) {
                IChatClient c = clientes.get(membro);
                if (c != null) {
                    try {
                        c.receberMsg("[" + grupo + "] " + remetente + ": " + msg);
                    } catch (Exception e) {
                        // se falhar a entrega para um membro, apenas logamos; não interrompe o loop
                        log("Falha ao enviar msgGrupo para " + membro + ": " + e.getMessage());
                    }
                }
            }
        }
    }

    @Override public String getAdminGrupo(String g) { return grupos.containsKey(g) ? grupos.get(g).getAdmin() : ""; }
    @Override public List<String> getMembrosGrupo(String g) { return grupos.containsKey(g) ? new ArrayList<>(grupos.get(g).getMembros()) : new ArrayList<>(); }
    @Override public List<String> getPendentesGrupo(String g) { return grupos.containsKey(g) ? new ArrayList<>(grupos.get(g).getPendentes()) : new ArrayList<>(); }

    private void notificarTodos() {
        List<String> us = new ArrayList<>(clientes.keySet());
        List<String> gr = new ArrayList<>(grupos.keySet());
        for (IChatClient c : clientes.values()) try { c.atualizarListas(us, gr); } catch (Exception e) {}
    }
}
