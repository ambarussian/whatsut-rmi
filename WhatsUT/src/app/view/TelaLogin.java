package app.view;

import app.rmi.IChatServer;
import java.awt.*;
import java.rmi.Naming;
import javax.swing.*;

public class TelaLogin extends JFrame {
    private JTextField txtUser;
    private JPasswordField txtPass;
    private IChatServer server;

    public TelaLogin() {
        // visual
        try { UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel"); } catch(Exception e){}

        setTitle("Login - WhatsUT");
        setSize(700, 450);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);
        
        Color fundo = new Color(255, 229, 242);
        JPanel mainPanel = new JPanel(new GridBagLayout());
        mainPanel.setBackground(fundo);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        add(mainPanel);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        try {
            server = (IChatServer) Naming.lookup("rmi://localhost/WhatsUTService");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "ERRO: Servidor não encontrado!\nRode o Server.java primeiro.");
            System.exit(1);
        }

        JLabel lblTitle = new JLabel("Bem-vindo ao WhatsUT", SwingConstants.CENTER);
        lblTitle.setFont(new Font("Arial", Font.BOLD, 18));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        mainPanel.add(lblTitle, gbc);

        gbc.gridwidth = 1; gbc.gridy++; gbc.gridx = 0;
        mainPanel.add(new JLabel("Usuário:"), gbc);
        gbc.gridx = 1;
        txtUser = new JTextField(15);
        mainPanel.add(txtUser, gbc);

        gbc.gridy++; gbc.gridx = 0;
        mainPanel.add(new JLabel("Senha:"), gbc);
        gbc.gridx = 1;
        txtPass = new JPasswordField(15);
        mainPanel.add(txtPass, gbc);

        gbc.gridy++; gbc.gridx = 0; gbc.gridwidth = 2;
        JPanel btnPanel = new JPanel(new FlowLayout());
        JButton btnLogin = new JButton("Entrar");
        JButton btnCad = new JButton("Criar Conta");
        
        // Estilo dos botões
        btnLogin.setBackground(new Color(216, 119, 173));
        btnLogin.setForeground(Color.BLACK);
        btnLogin.setFont(new Font("Arial", Font.BOLD, 14));
        btnCad.setFont(new Font("Arial", Font.BOLD, 14));
        
        btnPanel.add(btnCad);
        btnPanel.add(btnLogin);
        mainPanel.add(btnPanel, gbc);
        btnPanel.setBackground(fundo);

        btnCad.addActionListener(e -> new TelaCadastro(this, server).setVisible(true));
        btnLogin.addActionListener(e -> {
            try {
                TelaPrincipal chat = new TelaPrincipal(server, txtUser.getText());
                if(chat.conectar(new String(txtPass.getPassword()))) {
                    chat.setVisible(true); dispose();
                } else {
                    JOptionPane.showMessageDialog(this, "Login falhou! Verifique usuário/senha.");
                }
            } catch (Exception ex) { ex.printStackTrace(); }
        });
    }
}