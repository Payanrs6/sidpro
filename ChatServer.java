import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public class ChatServer {
    private static final int PORT = 5000;
    private ServerSocket serverSocket;
    private Map<String, ClientHandler> clients;
    private Map<String, Set<String>> groups;
    private Map<String, String> users; // HashMap pour stocker username -> password
    private ExecutorService threadPool;
    private boolean running;

    public ChatServer() {
        clients = new ConcurrentHashMap<>();
        groups = new ConcurrentHashMap<>();
        users = new ConcurrentHashMap<>();
        threadPool = Executors.newCachedThreadPool();
        running = false;
        initializeUsers(); // Initialiser avec quelques utilisateurs par défaut
    }

    private void initializeUsers() {
        // Initialiser avec quelques utilisateurs de test (username -> password)
        users.put("admin", "admin123");
        users.put("user1", "password1");
        users.put("user2", "password2");
        // Vous pouvez ajouter plus d'utilisateurs ici ou charger depuis un fichier
    }

    public synchronized boolean authenticateUser(String username, String password) {
        String storedPassword = users.get(username);
        return storedPassword != null && storedPassword.equals(password);
    }

    public synchronized void addUser(String username, String password) {
        users.put(username, password);
    }

    public synchronized boolean userExists(String username) {
        return users.containsKey(username);
    }

    public void start() {
        try {
            serverSocket = new ServerSocket(PORT);
            running = true;
            System.out.println("Chat Server started on port " + PORT);

            while (running) {
                Socket clientSocket = serverSocket.accept();
                ClientHandler clientHandler = new ClientHandler(clientSocket, this);
                threadPool.execute(clientHandler);
            }
        } catch (IOException e) {
            if (running) {
                System.err.println("Server error: " + e.getMessage());
            }
        }
    }

    public synchronized boolean isUsernameTaken(String username) {
        return clients.containsKey(username);
    }

    public synchronized void addClient(String username, ClientHandler handler) {
        clients.put(username, handler);
        broadcastUserList();
        System.out.println(username + " connected. Total clients: " + clients.size());
    }

    public synchronized void removeClient(String username) {
        clients.remove(username);
        // Remove user from all groups
        for (Set<String> groupMembers : groups.values()) {
            groupMembers.remove(username);
        }
        broadcastUserList();
        System.out.println(username + " disconnected. Total clients: " + clients.size());
    }

    public synchronized void broadcastUserList() {
        String userList = "USERLIST:" + String.join(",", clients.keySet());
        for (ClientHandler client : clients.values()) {
            client.sendMessage(userList);
        }
    }

    public synchronized void sendDirectMessage(String from, String to, String message) {
        ClientHandler recipient = clients.get(to);
        if (recipient != null) {
            recipient.sendMessage("MESSAGE:" + from + ":" + message);
        } else {
            ClientHandler sender = clients.get(from);
            if (sender != null) {
                sender.sendMessage("ERROR:User " + to + " not found");
            }
        }
    }

    public synchronized void createGroup(String groupName, String creator) {
        if (!groups.containsKey(groupName)) {
            groups.put(groupName, new HashSet<>());
            groups.get(groupName).add(creator);
            broadcastUserList();
            ClientHandler creatorHandler = clients.get(creator);
            if (creatorHandler != null) {
                creatorHandler.sendMessage("GROUP_CREATED:" + groupName);
            }
        } else {
            ClientHandler creatorHandler = clients.get(creator);
            if (creatorHandler != null) {
                creatorHandler.sendMessage("ERROR:Group " + groupName + " already exists");
            }
        }
    }

    public synchronized void addToGroup(String groupName, String username) {
        if (groups.containsKey(groupName)) {
            groups.get(groupName).add(username);
            broadcastUserList();
        }
    }

    public synchronized void sendGroupMessage(String from, String groupName, String message) {
        Set<String> groupMembers = groups.get(groupName);
        if (groupMembers != null && groupMembers.contains(from)) {
            for (String member : groupMembers) {
                if (!member.equals(from)) {
                    ClientHandler memberHandler = clients.get(member);
                    if (memberHandler != null) {
                        memberHandler.sendMessage("GROUP_MESSAGE:" + groupName + ":" + from + ":" + message);
                    }
                }
            }
        } else {
            ClientHandler sender = clients.get(from);
            if (sender != null) {
                sender.sendMessage("ERROR:You are not a member of group " + groupName);
            }
        }
    }

    public synchronized void broadcastMessage(String from, String message) {
        String broadcastMsg = "BROADCAST:" + from + ":" + message;
        for (ClientHandler client : clients.values()) {
            client.sendMessage(broadcastMsg);
        }
    }

    public synchronized Set<String> getGroups() {
        return groups.keySet();
    }

    public synchronized Set<String> getGroupMembers(String groupName) {
        return new HashSet<>(groups.getOrDefault(groupName, new HashSet<>()));
    }


    public void stop() {
        running = false;
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
            threadPool.shutdown();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        ChatServer server = new ChatServer();
        server.start();
    }
}

class ClientHandler implements Runnable {
    private Socket socket;
    private ChatServer server;
    private PrintWriter out;
    private BufferedReader in;
    private String username;

    public ClientHandler(Socket socket, ChatServer server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        try {
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            // Recevoir le nom d'utilisateur
            String receivedUsername = in.readLine();
            if (receivedUsername == null || receivedUsername.trim().isEmpty()) {
                sendMessage("ERROR:Nom d'utilisateur manquant");
                return;
            }

            // Recevoir le mot de passe
            String password = in.readLine();
            if (password == null || password.trim().isEmpty()) {
                sendMessage("ERROR:Mot de passe manquant");
                return;
            }

            receivedUsername = receivedUsername.trim();
            password = password.trim();
            
            // Vérifier l'authentification
            if (!server.authenticateUser(receivedUsername, password)) {
                sendMessage("ERROR:Nom d'utilisateur ou mot de passe incorrect");
                return;
            }

            // Vérifier si le nom d'utilisateur est déjà connecté
            if (server.isUsernameTaken(receivedUsername)) {
                sendMessage("ERROR:Ce nom d'utilisateur est déjà connecté");
                return;
            }

            // Authentification réussie
            username = receivedUsername;
            sendMessage("AUTH_SUCCESS");

            // Ajouter le client et envoyer la liste des utilisateurs
            server.addClient(username, this);

            // Continuer à écouter les messages du client
            String input;
            while ((input = in.readLine()) != null) {
                handleMessage(input);
            }
        } catch (IOException e) {
            System.err.println("Error handling client: " + e.getMessage());
        } finally {
            if (username != null) {
                server.removeClient(username);
            }
            try {
                socket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void handleMessage(String message) {
        if (message.startsWith("SEND:")) {
            String[] parts = message.substring(5).split(":", 2);
            if (parts.length == 2) {
                String recipient = parts[0];
                String msg = parts[1];
                server.sendDirectMessage(username, recipient, msg);
            }
        } else if (message.startsWith("CREATE_GROUP:")) {
            String groupName = message.substring(13);
            server.createGroup(groupName, username);
        } else if (message.startsWith("JOIN_GROUP:")) {
            String groupName = message.substring(11);
            server.addToGroup(groupName, username);
        } else if (message.startsWith("GROUP_SEND:")) {
            String[] parts = message.substring(11).split(":", 2);
            if (parts.length == 2) {
                String groupName = parts[0];
                String msg = parts[1];
                server.sendGroupMessage(username, groupName, msg);
            }
        } else if (message.startsWith("BROADCAST:")) {
            String msg = message.substring(10);
            server.broadcastMessage(username, msg);
        }
    }

    public void sendMessage(String message) {
        if (out != null) {
            out.println(message);
        }
    }
}

