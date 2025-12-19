package app.rmi;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface IChatServer extends Remote {
    // 1 Autenticação
    boolean login(String nome, String senha, IChatClient cliente) throws RemoteException;
    void logoff(String nome) throws RemoteException;
    
    // 2 Novo método para Tela de Cadastro
    boolean registrar(String nome, String senha) throws RemoteException;
    
    // 4 Chat Privado e [REQ 5] Arquivos
    void enviarMensagemPrivada(String remetente, String destinatario, String msg) throws RemoteException;
    void enviarArquivo(String remetente, String destinatario, String nomeArquivo, byte[] dados) throws RemoteException;

    // 3 Gestão de Grupos
    void criarGrupo(String nome, String criador) throws RemoteException;
    String solicitarEntradaGrupo(String nomeGrupo, String usuario) throws RemoteException;
    void msgGrupo(String grupo, String remetente, String msg) throws RemoteException;
    
    // 3 Admin de Grupo (Aprovação)
    void aprovarEntrada(String grupo, String admin, String usuarioAprovado) throws RemoteException;
    
    // 6 Admin de Grupo (Exclusão e Banimento)
    void removerDoGrupo(String grupo, String solicitante, String usuarioAlvo) throws RemoteException;
    String getAdminGrupo(String grupo) throws RemoteException;
    List<String> getMembrosGrupo(String grupo) throws RemoteException;
    List<String> getPendentesGrupo(String grupo) throws RemoteException;
}