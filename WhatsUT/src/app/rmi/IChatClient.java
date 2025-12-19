package app.rmi;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface IChatClient extends Remote {
    void receberMsg(String texto) throws RemoteException;
    void atualizarListas(List<String> usuarios, List<String> grupos) throws RemoteException;
    
    void receberArquivo(String remetente, String nomeArquivo, byte[] dados) throws RemoteException;
}