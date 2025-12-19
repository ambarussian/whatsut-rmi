package app.view;

import app.rmi.IChatServer;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class TelaCadastro extends JDialog {

    public TelaCadastro(Frame parent, IChatServer server) {
        super(parent, "Novo Cadastro", true);

        setSize(700, 450);
        setLocationRelativeTo(parent);
        setResizable(false);

        Color fundo = new Color(255, 229, 242);
        JPanel painel = new JPanel(new GridBagLayout());
        painel.setBackground(fundo);
        painel.setBorder(new EmptyBorder(20, 20, 20, 20));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.anchor = GridBagConstraints.WEST;

        JLabel titulo = new JLabel("Novo Cadastro");
        titulo.setFont(new Font("Arial", Font.BOLD, 18));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        painel.add(titulo, gbc);

        gbc.gridwidth = 1;
        gbc.anchor = GridBagConstraints.WEST;

        // --- Campo Usuário ---
        JLabel lblUser = new JLabel("Usuário:");
        lblUser.setFont(new Font("Arial", Font.PLAIN, 15));
        gbc.gridx = 0;
        gbc.gridy = 1;
        painel.add(lblUser, gbc);

        JTextField txtUser = new JTextField(15);
        gbc.gridx = 1;
        painel.add(txtUser, gbc);

        // --- Campo Senha ---
        JLabel lblPass = new JLabel("Senha:");
        lblPass.setFont(new Font("Arial", Font.PLAIN, 15));
        gbc.gridx = 0;
        gbc.gridy = 2;
        painel.add(lblPass, gbc);

        JPasswordField txtPass = new JPasswordField(15);
        gbc.gridx = 1;
        painel.add(txtPass, gbc);

        // --- Botão Cadastrar ---
        JButton btnCadastrar = new JButton("Cadastrar");
        btnCadastrar.setPreferredSize(new Dimension(120, 30));
        btnCadastrar.setBackground(new Color(216, 119, 173));
        btnCadastrar.setFont(new Font("Arial", Font.BOLD, 14));

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        painel.add(btnCadastrar, gbc);

        add(painel);

        // --- Ação do botão ---
        btnCadastrar.addActionListener(e -> {
            String user = txtUser.getText();
            String pass = new String(txtPass.getPassword());

            if (user.isEmpty() || pass.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Preencha todos os campos!");
                return;
            }

            try {
                if (server.registrar(user, pass)) {
                    JOptionPane.showMessageDialog(this, "Usuário criado com sucesso!");
                    dispose();
                } else {
                    JOptionPane.showMessageDialog(this, "Usuário já existe!");
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        });
    }
}
