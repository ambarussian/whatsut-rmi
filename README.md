# WhatsUT - Projeto RMI

## Introdução
Este estudo propõe a criação de um chat de conversas em linguagem Java com o uso da biblioteca Swing. O chat utiliza RMI para administrar a comunicação entre servidor e cliente (usuários e grupos).

---

## Objetivos
- Autenticação criptografada: o usuário precisa estar cadastrado para utilizar, e seu acesso deve ser feito via senha.
- Listagem de usuários: ao realizar o login, uma lista de usuários é apresentada, indicando usuários atualmente logados e disponíveis para chat.
- Listagem de grupos: uma lista de grupos existentes é apresentada. O cliente poderá pedir para entrar no grupo de conversa, sendo aprovado ou não pelo criador do grupo de conversação.
- Dois modos de chat: chat privado, permitindo a conversação entre duas pessoas apenas; e chat em grupo, permitindo com que várias pessoas possam se juntar a uma conversa. No caso da conversa em grupo, o usuário que criou pode dar permissão a outros usuários para entrada.
- Envio de arquivos: em chats privados, um usuário poderá enviar arquivos ao outro usuário.
- Exclusão: um usuário poderá requisitar ao servidor que um usuário seja banido da aplicação. Banir um usuário do grupo é tarefa do administrador do grupo. Caso o administrador do grupo saia, o aplicativo deve decidir quem será o novo administrador, ou se o grupo seja eliminado. Tal opção pode ser ajustada no momento da criação do chat em grupo. 

---

## Arquitetura
- `model`: contém as pessoas representadas (Usuario.java e Grupo.java).
- `rmi`: contém as interfaces (IChatClient.java e IChatServer.java).
- `server`: onde de fato a administração do chat e conexão RMI acontecem.
- `util`: cuida da criptografia do projeto utilizando hash.
- `view`: contém as telas do projeto (TelaCadastro.java, TelaLogin.java e TelaPrincipal.java)
- `Main.java`: onde nosso projeto se inicia.

---

## Como executar:
1. Compile server.java
2. Compile Main.java
