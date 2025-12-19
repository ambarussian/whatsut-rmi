package app.view;

import app.rmi.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.*;
import java.nio.file.Files;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class TelaPrincipal extends JFrame {

    private IChatServer server;
    private String meuNome;
    private ClientCallback callback;

    // UI Components
    private JTextPane areaChat; // suporte a HTML/imagens
    private JTextField txtMsg;
    private JList<String> listUsers, listGroups, listMembros;
    private DefaultListModel<String> modelUsers, modelGroups, modelMembros;
    private JLabel lblCabecalho;
    
    // Botões Admin
    private JButton btnAdminRequests, btnAdminKick; 

    // Estado
    private String chatAtual = null;
    private boolean isGrupo = false;
    private Map<String, StringBuilder> historico = new HashMap<>();
    private Map<String, Integer> notificacoes = new HashMap<>();

    private static final Color LATERAL_COLOR = new Color(255, 229, 242);

    public TelaPrincipal(IChatServer server, String nome) {
        this.server = server;
        this.meuNome = nome;
        montarTela();
    }

    public boolean conectar(String senha) {
        try {
            callback = new ClientCallback();
            return server.login(meuNome, senha, callback);
        } catch (Exception e) { return false; }
    }

    // --- CALLBACK DO CLIENTE ---
    public class ClientCallback extends UnicastRemoteObject implements IChatClient {
        public ClientCallback() throws RemoteException { super(); }

        @Override
        public void receberMsg(String msg) throws RemoteException {
            SwingUtilities.invokeLater(() -> {

                // [SYNC] Atualização silenciosa
                if (msg.startsWith("###UPDATE_MEMBERS###:")) {
                    String g = msg.split(":")[1];
                    if (isGrupo && chatAtual != null && chatAtual.equals(g)) atualizarPainelAdmin(chatAtual);
                    return; // não mostrar no chat
                }

                // [BAN] comando especial para banidos
                if (msg.startsWith("###BANIDO###:")) {
                    String g = msg.split(":")[1];
                    JOptionPane.showMessageDialog(TelaPrincipal.this, "VOCÊ FOI BANIDO DE: " + g);
                    if (g.equals(chatAtual)) {
                        chatAtual = null; areaChat.setText("");
                        lblCabecalho.setText("Selecione um chat...");
                        modelMembros.clear();
                        btnAdminRequests.setVisible(false); btnAdminKick.setVisible(false);
                    }
                    return;
                }

                // --- CORREÇÃO: extrair origem ANTES de usar notificações ---
                String origem = extrairOrigem(msg);

                // Atualiza histórico (usamos fragmentos HTML)
                historico.putIfAbsent(origem, new StringBuilder());
                historico.get(origem).append(escapeForHtml(msg)).append("<br>");

                // Notificação se não é o chat atual
                if (!origem.equals(chatAtual)) {
                    notificacoes.put(origem, notificacoes.getOrDefault(origem, 0) + 1);
                    atualizarListaUsuarios(); // aqui deveria mostrar (Nome (1)) mas por algum motivo divino n mostra
                    atualizarListaGrupos();
                    Toolkit.getDefaultToolkit().beep();
                } else {
                    // Se for o chat atual, atualiza a area imediatamente
                    atualizarAreaChat(origem);
                }
            });
        }

        // SISTEMA DE VISUALIZAÇÃO DE ARQUIVOS
        @Override
        public void receberArquivo(String remetente, String nome, byte[] dados) throws RemoteException {
            SwingUtilities.invokeLater(() -> {
                try {
                    String userHome = System.getProperty("user.home");
                    File pasta = new File(userHome, "WhatsUT_Downloads");
                    if (!pasta.exists()) pasta.mkdirs();

                    File arquivo = new File(pasta, System.currentTimeMillis() + "_" + nome);
                    try (FileOutputStream fos = new FileOutputStream(arquivo)) {
                        fos.write(dados);
                    }

                    String origem = isGrupo ? chatAtual : remetente;
                    if (origem == null) origem = "Geral";

                    historico.putIfAbsent(origem, new StringBuilder());

                    String lower = nome.toLowerCase();

                    StringBuilder html = new StringBuilder();
                    html.append("<div style='margin:10px;padding:8px;border:1px solid #ccc;")
                        .append("border-radius:6px;background:#f9f9f9;'>")
                        .append("<b>📄 Arquivo recebido de ").append(escapeForHtml(remetente)).append(":</b><br>")
                        .append("<b>").append(escapeForHtml(nome)).append("</b><br>");

                    // Image preview (tamanho reduzido)
                    if (lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
                        lower.endsWith(".png") || lower.endsWith(".gif")) {

                        String path = arquivo.toURI().toURL().toString();
                        html.append("<img src='").append(path)
                                .append("' style='max-width:50px; max-height:20px; display:block; margin-top:6px; border-radius:6px;'><br>");
                    }

                    // Mostrar TXT no chat
                    if (lower.endsWith(".txt")) {
                        String conteudo = new String(dados, "UTF-8")
                                .replace("<", "&lt;").replace(">", "&gt;")
                                .replace("\n", "<br>");
                        html.append("<div style='white-space:pre-wrap;background:#eee;margin-top:6px;padding:6px;border-radius:4px;'>")
                            .append(conteudo).append("</div>");
                    }

                    // Link para abrir/download
                    html.append("<a href='").append(arquivo.toURI().toURL().toExternalForm()).append("'>📂 Abrir arquivo</a>");
                    html.append("</div><br>");

                    historico.get(origem).append(html.toString());

                    // Notifica / atualiza
                    if (!origem.equals(chatAtual)) {
                        notificacoes.put(origem, notificacoes.getOrDefault(origem, 0) + 1);
                        atualizarListaUsuarios();
                        atualizarListaGrupos();
                    } else {
                        atualizarAreaChat(origem);
                    }

                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
        }

        @Override
        public void atualizarListas(List<String> u, List<String> g) throws RemoteException {
            SwingUtilities.invokeLater(() -> {
                // Atualizamos os modelos usando nossos métodos que preservam notificações
                rebuildUsersFromServer(u);
                rebuildGroupsFromServer(g);
            });
        }
    }

    // --- MONTAGEM DA UI ---
    private void montarTela() {
        getContentPane().setBackground(LATERAL_COLOR);
        try { UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel"); } catch(Exception e){}
        setTitle("WhatsUT - " + meuNome); setSize(1000, 650);
        setDefaultCloseOperation(EXIT_ON_CLOSE); setLayout(new BorderLayout());

        // Esquerda: painéis de Usuários e Grupos (empilhados)
        modelUsers = new DefaultListModel<>(); listUsers = criarLista(modelUsers);
        modelGroups = new DefaultListModel<>(); listGroups = criarLista(modelGroups);

        listUsers.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                  int index, boolean isSelected, boolean cellHasFocus) {
        
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
        
                lbl.setOpaque(true);
                lbl.setFont(lbl.getFont().deriveFont(Font.BOLD));
        
                if (isSelected) {
                    lbl.setBackground(new Color(189, 102, 158));
                } else {
                    lbl.setBackground(Color.WHITE);
                }
                lbl.setForeground(Color.BLACK);
        
                return lbl;
            }
        });

        listGroups.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                lbl.setOpaque(true);
                lbl.setFont(lbl.getFont().deriveFont(Font.BOLD));
        
                if (isSelected) {
                    lbl.setBackground(new Color(189, 102, 158)); // rosa
                } else {
                    lbl.setBackground(Color.WHITE);
                }
                lbl.setForeground(Color.BLACK);
        
                return lbl;
            }
        });        
        
        // Renderer para lista de membros (não mostra notificações)
        listMembros = criarLista(new DefaultListModel<>());
        modelMembros = (DefaultListModel<String>) listMembros.getModel();
        listMembros.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                lbl.setOpaque(true);
                if (isSelected) {
                    lbl.setBackground(new Color(189, 102, 158));
                } else {
                    lbl.setBackground(Color.WHITE);
                }
                lbl.setBorder(BorderFactory.createEmptyBorder(4,8,4,8));
                return lbl;
            }
        });

        JPanel pEsq = new JPanel(new GridLayout(2, 1)); pEsq.setPreferredSize(new Dimension(250, 0));
        pEsq.setBorder(new EmptyBorder(6,6,6,6));
        pEsq.add(painelLista("💬 Usuários", listUsers)); // talvez emojis n estejam aparecendo por causa do tamanho das letras
        pEsq.add(painelLista("👥 Grupos", listGroups));
        pEsq.setBackground(LATERAL_COLOR);
        add(pEsq, BorderLayout.WEST);

        // Centro
        JPanel pCentro = new JPanel(new BorderLayout());
        pCentro.setBackground(LATERAL_COLOR);
        pCentro.setBorder(new EmptyBorder(6,0,6,0));
        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT));
        lblCabecalho = new JLabel("Chat WhatsUT");
        lblCabecalho.setFont(new Font("Arial", Font.BOLD, 16));
        header.add(lblCabecalho);
        header.setBackground(LATERAL_COLOR);
        pCentro.add(header, BorderLayout.NORTH);

        // Componente de chat com suporte a HTML
        areaChat = new JTextPane();
        areaChat.setContentType("text/html");
        areaChat.setEditable(false);
        areaChat.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        JScrollPane sc = new JScrollPane(areaChat);
        pCentro.add(sc, BorderLayout.CENTER);

        areaChat.addHyperlinkListener(e -> {
            if (e.getEventType() == javax.swing.event.HyperlinkEvent.EventType.ACTIVATED) {
                try {
                    Desktop.getDesktop().browse(e.getURL().toURI());
                } catch (Exception ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(this, "Erro ao abrir o arquivo.");
                }
            }
        });        

        JPanel pEnvio = new JPanel(new BorderLayout());
        pEnvio.setBorder(new EmptyBorder(5,5,5,5));
        txtMsg = new JTextField(); txtMsg.setFont(new Font("Arial", Font.PLAIN, 14));
        JButton btnEnv = new JButton("➤");
        JButton btnArq = new JButton("📎"); btnArq.setToolTipText("Enviar Arquivo");
        JButton btnPasta = new JButton("📂"); btnPasta.setToolTipText("Abrir Pasta Downloads");
        
        JPanel pTools = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pTools.add(btnArq); pTools.add(btnPasta);
        pTools.setOpaque(true);
        pTools.setBackground(LATERAL_COLOR);

        
        pEnvio.add(pTools, BorderLayout.WEST); pEnvio.add(txtMsg, BorderLayout.CENTER); pEnvio.add(btnEnv, BorderLayout.EAST);
        pCentro.add(pEnvio, BorderLayout.SOUTH);
        add(pCentro, BorderLayout.CENTER);
        pEnvio.setOpaque(true);
        pEnvio.setBackground(LATERAL_COLOR);


        // Direita (Participantes / Admin)
        JPanel pDir = new JPanel(new BorderLayout()); pDir.setPreferredSize(new Dimension(220, 0));
        JPanel pAdmin = new JPanel(new GridLayout(3, 1, 5, 5));
        pAdmin.setBorder(new EmptyBorder(5,5,5,5));
        pDir.setBorder(new EmptyBorder(6,6,6,6));
        pDir.setBackground(LATERAL_COLOR);
        pAdmin.setBackground(LATERAL_COLOR);
        JButton btnCriar = new JButton("➕ Novo Grupo");
        btnAdminRequests = new JButton("🔔 Solicitações"); btnAdminKick = new JButton("⛔ Banir");
        btnAdminRequests.setVisible(false); btnAdminKick.setVisible(false);
        pAdmin.add(btnAdminRequests); pAdmin.add(btnAdminKick); pAdmin.add(btnCriar);
        
        JLabel titulo = new JLabel(" Participantes", SwingConstants.CENTER);
        titulo.setFont(new Font("Arial", Font.BOLD, 12));
        pDir.add(titulo, BorderLayout.NORTH);        
        pDir.add(new JScrollPane(listMembros), BorderLayout.CENTER);
        pDir.add(pAdmin, BorderLayout.SOUTH);
        add(pDir, BorderLayout.EAST);

// Clique em USUÁRIO
listUsers.addMouseListener(new MouseAdapter() {
    @Override
    public void mouseClicked(MouseEvent e) {
        String usuario = listUsers.getSelectedValue();
        if (usuario == null) return;

        // limpar seleção cruzada
        listGroups.clearSelection();

        // abrir chat corretamente
        abrirChat(usuario, false);
    }
});

// Clique em GRUPO
listGroups.addMouseListener(new MouseAdapter() {
    @Override
    public void mouseClicked(MouseEvent e) {
        String grupo = listGroups.getSelectedValue();
        if (grupo == null) return;

        // limpar seleção cruzada
        listUsers.clearSelection();

        // tentar entrar e abrir o grupo
        tentarEntrarGrupo(grupo);
    }
});

        btnEnv.addActionListener(e -> enviarMsg());
        txtMsg.addActionListener(e -> enviarMsg());
        
        btnCriar.addActionListener(e -> {
            String n = JOptionPane.showInputDialog(this, "Nome do Grupo:");
            if(n!=null && !n.isEmpty()) try{server.criarGrupo(n, meuNome);}catch(Exception ex){}
        });

        // Arquivo
        btnArq.addActionListener(e -> {
            if (isGrupo || chatAtual == null) {
                JOptionPane.showMessageDialog(this, "Envio de arquivos apenas em Privado.");
                return;
            }
            JFileChooser fc = new JFileChooser();
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    File f = fc.getSelectedFile();
                    server.enviarArquivo(meuNome, chatAtual, f.getName(), Files.readAllBytes(f.toPath()));
                    salvarHistorico(chatAtual, "📎 Você enviou: " + f.getName());
                } catch(Exception ex) {}
            }
        });
        
        // Abrir Pasta
        btnPasta.addActionListener(e -> {
            try {
                File p = new File(System.getProperty("user.home"), "WhatsUT_Downloads");
                if(!p.exists()) p.mkdirs();
                Desktop.getDesktop().open(p);
            } catch(Exception ex) {}
        });

        // Admin
        btnAdminRequests.addActionListener(e -> {
            try {
                List<String> p = server.getPendentesGrupo(chatAtual);
                if(p.isEmpty()) { JOptionPane.showMessageDialog(this, "Nenhuma solicitação."); return; }
                String a = (String)JOptionPane.showInputDialog(this,"Aprovar:","Admin",3,null,p.toArray(),p.get(0));
                if(a!=null) server.aprovarEntrada(chatAtual,meuNome,a);
                server.msgGrupo(chatAtual, meuNome, a + " entrou no chat");
            } catch(Exception ex){}
        });

        btnAdminKick.addActionListener(e -> {
            String a = listMembros.getSelectedValue();
            if(a==null) return;
            int conf = JOptionPane.showConfirmDialog(this, "Banir " + a + "?", "Banir", JOptionPane.YES_NO_OPTION);
            if(conf == JOptionPane.YES_OPTION) try{server.removerDoGrupo(chatAtual,meuNome,a);}catch(Exception ex){}
        });
    }

    // --- AUXILIARES ---
    private JList<String> criarLista(DefaultListModel<String> m) {
        JList<String> l = new JList<>(m); l.setFixedCellHeight(28); l.setFont(new Font("Arial", 0, 14));
        return l;
    }
    private JPanel painelLista(String t, JList<String> l) {
        JPanel p = new JPanel(new BorderLayout());
        JLabel lbl = new JLabel(" " + t); lbl.setFont(new Font("Arial", 1, 12)); lbl.setOpaque(true); lbl.setBackground(LATERAL_COLOR);
        p.add(lbl, BorderLayout.NORTH); p.add(new JScrollPane(l), BorderLayout.CENTER);
        return p;
    }

    private void tentarEntrarGrupo(String g) {
        new Thread(()->{ try{
            String s = server.solicitarEntradaGrupo(g, meuNome);
            SwingUtilities.invokeLater(()->{
                if(s.equals("Aprovado")||s.equals("Membro")) abrirChat(g, true);
                else if(s.equals("Pendente")) JOptionPane.showMessageDialog(this,"Aguardando aprovação do Admin.");
                else JOptionPane.showMessageDialog(this,"Entrada negada (Banido).");
            });
        }catch(Exception e){}}).start();
    }
    
    private void abrirChat(String n, boolean g) {
        if (n == null) return;
    
        chatAtual = n;
        isGrupo = g;
    
        // 1️ LIMPAR SELEÇÃO DE LISTAS ANTERIORES
        listUsers.clearSelection();
        listGroups.clearSelection();
    
        // 2️ FORÇAR SELEÇÃO DO ITEM ATUAL
        if (g) {
            listGroups.setSelectedValue(chatAtual, true);
        } else {
            listUsers.setSelectedValue(chatAtual, true);
        }
    
        // 3️ ZERA NOTIFICAÇÕES DESSE CHAT
        notificacoes.put(chatAtual, 0);
        atualizarListaUsuarios();
        atualizarListaGrupos();
    
        // 4️ CABEÇALHO
        lblCabecalho.setText(g ? ("👥 " + n) : ("💬 " + n));
        lblCabecalho.setForeground(new Color(189, 102, 158)); // rosa
    
        // 5️ GARANTE HISTÓRICO
        historico.putIfAbsent(n, new StringBuilder());
        atualizarAreaChat(n);
    
        // 6️ PAINEL DO ADMIN OU LIMPEZA
        if (g) {
            atualizarPainelAdmin(n);
        } else {
            btnAdminRequests.setVisible(false);
            btnAdminKick.setVisible(false);
            modelMembros.clear();
        }
    }    
    
    private void atualizarPainelAdmin(String g) {
        if (g == null) return;
        new Thread(()->{try{
            String adm = server.getAdminGrupo(g); List<String> m = server.getMembrosGrupo(g);
            boolean souAdm = adm.equals(meuNome);
            SwingUtilities.invokeLater(()->{
                modelMembros.clear(); m.forEach(modelMembros::addElement);
                btnAdminRequests.setVisible(souAdm); btnAdminKick.setVisible(souAdm);
            });
        }catch(Exception e){}}).start();
    }
    
    private void enviarMsg() {
    String t = txtMsg.getText().trim();
    if (t.isEmpty() || chatAtual == null) return;
    try {
        if (isGrupo) {
            server.msgGrupo(chatAtual, meuNome, t);
            // registra no histórico do grupo
            salvarHistorico(chatAtual, "Eu: " + t);
        } else {
            // Normaliza o destino para evitar "decorações" (ex: "Joao (online)", "Joao (1)", "[Joao]")
            String destino = chatAtual;
            if (destino == null) return;

            // Remove sufixo tipo " (online)" ou " (1)"
            int par = destino.indexOf(" (");
            if (par != -1) destino = destino.substring(0, par).trim();

            // Se estiver no formato "[Nome]" extrai o conteúdo
            if (destino.startsWith("[") && destino.contains("]")) {
                int end = destino.indexOf("]");
                if (end > 1) destino = destino.substring(1, end).trim();
            }

            // Envia como privado usando o nome "limpo"
            server.enviarMensagemPrivada(meuNome, destino, t);

            // Mantém histórico do privado (marca como PVT)
            salvarHistorico(destino, "(PVT) " + meuNome + ": " + t);
        }

        // limpa o campo após enviar
        txtMsg.setText("");
    } catch (Exception e) {
        e.printStackTrace();
    }
}

    
    private void salvarHistorico(String u, String m) {
        historico.putIfAbsent(u, new StringBuilder());
        historico.get(u).append(escapeForHtml(m)).append("<br>");
        if(u.equals(chatAtual)) atualizarAreaChat(u);
    }

    // Helper para renderizar o chat com wrapper HTML
    private void atualizarAreaChat(String origem) {
        String conteúdo = historico.getOrDefault(origem, new StringBuilder()).toString();
        areaChat.setText(wrapHtml(conteúdo));
        areaChat.setCaretPosition(areaChat.getDocument().getLength());
    }

    private String wrapHtml(String inner) {
        return "<html><body style='font-family: Arial; font-size:12px;'>" + inner + "</body></html>";
    }

    private String escapeForHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
    
    private String extrairOrigem(String m) {
        if (m == null) return chatAtual != null ? chatAtual : "Geral";
        if(m.startsWith("(PVT) ")) try { return m.substring(6, m.indexOf(":")); } catch(Exception e) {}
        if(m.startsWith("[")) try { return m.substring(1, m.indexOf("]")); } catch(Exception e) {}
        return chatAtual!=null?chatAtual:"Geral";
    }

    // Reconstrói a lista de usuários preservando notificações
    private void rebuildUsersFromServer(List<String> users) {
        modelUsers.clear();
        for (String u : users) {
            if (!u.equals(meuNome)) modelUsers.addElement(u);
            // garante que existam entradas no mapa de notificações
            notificacoes.putIfAbsent(u, 0);
        }
        // remove notificações de usuários desconectados
        notificacoes.keySet().removeIf(k -> !users.contains(k) && !k.equals(meuNome));
    }

    // Reconstrói a lista de grupos preservando notificações
    private void rebuildGroupsFromServer(List<String> groups) {
        String selecionado = listGroups.getSelectedValue();
    
        modelGroups.clear();
        for (String g : groups) {
            modelGroups.addElement(g);
            notificacoes.putIfAbsent(g, 0);
        }
    
        // restaura seleção
        if (selecionado != null && groups.contains(selecionado)) {
            listGroups.setSelectedValue(selecionado, true);
        }
    }    

    // Atualiza visualmente a lista de usuários (com notificações)
    private void atualizarListaUsuarios() {
        // Força repaint do JList para que o renderer mostre os counters atualizados
        listUsers.repaint();
    }

    // Atualiza visualmente a lista de grupos
    private void atualizarListaGrupos() {
        listGroups.repaint();
    }
}
