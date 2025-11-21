import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.util.*;

public class ChatClient extends JFrame {
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private String username;
    private boolean connected = false;

    // UI Components
    private JList<String> userList;
    private DefaultListModel<String> userListModel;
    private JList<String> groupList;
    private DefaultListModel<String> groupListModel;
    private JTextField groupNameField;
    private JButton createGroupButton;
    private JButton joinGroupButton;
    private JButton broadcastButton;
    private JTextField broadcastField;

    // Chat windows management
    private Map<String, ChatWindow> chatWindows;
    private JDialog broadcastDialog;
    private JTextArea broadcastMessageArea;
    private JTextArea broadcastInputArea;
    private JLabel broadcastStatusLabel;
    private JLabel statusLabel;

    public ChatClient() {
        chatWindows = new HashMap<>();
        broadcastDialog = null;
        initializeUI();
        connectToServer();
    }

    private void initializeUI() {
        setTitle("Chat Client - " + (username != null ? username : "Connecting..."));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(350, 700);
        setLocationRelativeTo(null);

        // Modern color scheme
        Color primaryColor = new Color(99, 102, 241); // Indigo
        Color secondaryColor = new Color(139, 92, 246); // Purple
        Color backgroundColor = new Color(249, 250, 251); // Light gray
        Color cardColor = Color.WHITE;
        Color textColor = new Color(31, 41, 55); // Dark gray

        // Main panel with gradient background
        JPanel mainPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                GradientPaint gradient = new GradientPaint(0, 0, new Color(99, 102, 241, 20), 
                    0, getHeight(), new Color(139, 92, 246, 20));
                g2d.setPaint(gradient);
                g2d.fillRect(0, 0, getWidth(), getHeight());
                g2d.dispose();
            }
        };
        mainPanel.setBackground(backgroundColor);

        // Top panel - Status with modern design
        JPanel statusPanel = new JPanel(new BorderLayout());
        statusPanel.setBackground(primaryColor);
        statusPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        statusLabel = new JLabel("Connecting...");
        statusLabel.setForeground(Color.WHITE);
        statusLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        statusPanel.add(statusLabel, BorderLayout.CENTER);

        // User list with modern design
        userListModel = new DefaultListModel<>();
        userList = new JList<>(userListModel);
        userList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        userList.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        userList.setBackground(cardColor);
        userList.setForeground(textColor);
        userList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                label.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(229, 231, 235)),
                    BorderFactory.createEmptyBorder(10, 15, 10, 15)
                ));
                if (isSelected) {
                    label.setBackground(new Color(primaryColor.getRed(), primaryColor.getGreen(), primaryColor.getBlue(), 20));
                    label.setForeground(primaryColor);
                } else {
                    label.setBackground(cardColor);
                    label.setForeground(textColor);
                }
                label.setOpaque(true);
                return label;
            }
        });
        userList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    String selectedUser = userList.getSelectedValue();
                    if (selectedUser != null) {
                        openChatWindow(selectedUser, false);
                    }
                }
            }
        });
        JScrollPane userScrollPane = new JScrollPane(userList);
        userScrollPane.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(229, 231, 235), 1),
                ">> Utilisateurs en ligne (Double-clic pour chatter)",
                0, 0,
                new Font("Segoe UI", Font.BOLD, 12),
                textColor
            ),
            BorderFactory.createEmptyBorder(5, 5, 5, 5)
        ));
        userScrollPane.setBackground(cardColor);

        // Group list with modern design
        groupListModel = new DefaultListModel<>();
        groupList = new JList<>(groupListModel);
        groupList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        groupList.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        groupList.setBackground(cardColor);
        groupList.setForeground(textColor);
        groupList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                label.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(229, 231, 235)),
                    BorderFactory.createEmptyBorder(10, 15, 10, 15)
                ));
                if (isSelected) {
                    label.setBackground(new Color(secondaryColor.getRed(), secondaryColor.getGreen(), secondaryColor.getBlue(), 20));
                    label.setForeground(secondaryColor);
                } else {
                    label.setBackground(cardColor);
                    label.setForeground(textColor);
                }
                label.setOpaque(true);
                return label;
            }
        });
        groupList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    String selectedGroup = groupList.getSelectedValue();
                    if (selectedGroup != null) {
                        openChatWindow(selectedGroup, true);
                    }
                }
            }
        });
        JScrollPane groupScrollPane = new JScrollPane(groupList);
        groupScrollPane.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(229, 231, 235), 1),
                ">> Groupes (Double-clic pour chatter)",
                0, 0,
                new Font("Segoe UI", Font.BOLD, 12),
                textColor
            ),
            BorderFactory.createEmptyBorder(5, 5, 5, 5)
        ));
        groupScrollPane.setBackground(cardColor);

        // Broadcast panel with modern design
        JPanel broadcastPanel = new JPanel(new BorderLayout(8, 8));
        broadcastPanel.setBackground(cardColor);
        broadcastPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(229, 231, 235), 1),
                "[BROADCAST] Message à tous",
                0, 0,
                new Font("Segoe UI", Font.BOLD, 12),
                textColor
            ),
            BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
        
        broadcastField = new JTextField();
        broadcastField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        broadcastField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(209, 213, 219), 1),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        broadcastField.setEditable(false);
        broadcastField.setText("Cliquez sur le bouton pour ouvrir la fenêtre de Broadcast");
        broadcastField.setBackground(new Color(243, 244, 246));
        broadcastField.setForeground(new Color(107, 114, 128));
        
        broadcastButton = new JButton("📢 Ouvrir Broadcast");
        broadcastButton.setFont(new Font("Segoe UI", Font.BOLD, 12));
        broadcastButton.setBackground(new Color(251, 146, 60)); // Orange
        broadcastButton.setForeground(Color.WHITE);
        broadcastButton.setFocusPainted(false);
        broadcastButton.setBorderPainted(false);
        broadcastButton.setPreferredSize(new Dimension(160, 35));
        broadcastButton.addActionListener(e -> openBroadcastDialog());
        broadcastButton.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                broadcastButton.setBackground(new Color(249, 115, 22));
            }
            @Override
            public void mouseExited(MouseEvent e) {
                broadcastButton.setBackground(new Color(251, 146, 60));
            }
        });
        
        JPanel broadcastInputPanel = new JPanel(new BorderLayout(8, 0));
        broadcastInputPanel.setOpaque(false);
        broadcastInputPanel.add(broadcastField, BorderLayout.CENTER);
        broadcastInputPanel.add(broadcastButton, BorderLayout.EAST);
        
        broadcastPanel.add(broadcastInputPanel, BorderLayout.CENTER);
        
        // Légende informative
        JLabel infoLabel = new JLabel("<html><small>Ouvrez la fenêtre de Broadcast pour envoyer des messages à tous les utilisateurs connectés</small></html>");
        infoLabel.setForeground(new Color(107, 114, 128));
        infoLabel.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        infoLabel.setBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0));
        broadcastPanel.add(infoLabel, BorderLayout.SOUTH);

        // Group management with modern design
        JPanel groupPanel = new JPanel(new BorderLayout(8, 8));
        groupPanel.setBackground(cardColor);
        groupPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(229, 231, 235), 1),
                "Gestion des Groupes",
                0, 0,
                new Font("Segoe UI", Font.BOLD, 12),
                textColor
            ),
            BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
        
        groupNameField = new JTextField();
        groupNameField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        groupNameField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(209, 213, 219), 1),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        groupNameField.addActionListener(e -> createGroup());

        JPanel buttonPanel = new JPanel(new GridLayout(1, 2, 8, 0));
        buttonPanel.setOpaque(false);
        createGroupButton = new JButton("[+] Créer");
        createGroupButton.setFont(new Font("Segoe UI", Font.BOLD, 11));
        createGroupButton.setBackground(primaryColor);
        createGroupButton.setForeground(Color.WHITE);
        createGroupButton.setFocusPainted(false);
        createGroupButton.setBorderPainted(false);
        createGroupButton.addActionListener(e -> createGroup());
        createGroupButton.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                createGroupButton.setBackground(new Color(79, 70, 229));
            }
            @Override
            public void mouseExited(MouseEvent e) {
                createGroupButton.setBackground(primaryColor);
            }
        });
        
        joinGroupButton = new JButton("[+] Rejoindre");
        joinGroupButton.setFont(new Font("Segoe UI", Font.BOLD, 11));
        joinGroupButton.setBackground(secondaryColor);
        joinGroupButton.setForeground(Color.WHITE);
        joinGroupButton.setFocusPainted(false);
        joinGroupButton.setBorderPainted(false);
        joinGroupButton.addActionListener(e -> joinGroup());
        joinGroupButton.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                joinGroupButton.setBackground(new Color(124, 58, 237));
            }
            @Override
            public void mouseExited(MouseEvent e) {
                joinGroupButton.setBackground(secondaryColor);
            }
        });
        
        buttonPanel.add(createGroupButton);
        buttonPanel.add(joinGroupButton);

        groupPanel.add(groupNameField, BorderLayout.NORTH);
        groupPanel.add(buttonPanel, BorderLayout.CENTER);

        // Left panel container
        JPanel leftPanel = new JPanel(new BorderLayout(0, 10));
        leftPanel.setOpaque(false);
        leftPanel.add(userScrollPane, BorderLayout.CENTER);
        leftPanel.add(groupScrollPane, BorderLayout.SOUTH);

        // Main container
        JPanel contentPanel = new JPanel(new BorderLayout(0, 10));
        contentPanel.setOpaque(false);
        contentPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        contentPanel.add(statusPanel, BorderLayout.NORTH);
        contentPanel.add(leftPanel, BorderLayout.CENTER);
        
        JPanel bottomPanel = new JPanel(new BorderLayout(0, 10));
        bottomPanel.setOpaque(false);
        bottomPanel.add(broadcastPanel, BorderLayout.NORTH);
        bottomPanel.add(groupPanel, BorderLayout.SOUTH);
        contentPanel.add(bottomPanel, BorderLayout.SOUTH);

        mainPanel.add(contentPanel, BorderLayout.CENTER);

        add(mainPanel);

        // Window close handler
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                disconnect();
                // Close all chat windows
                for (ChatWindow window : chatWindows.values()) {
                    window.dispose();
                }
                // Close broadcast dialog
                if (broadcastDialog != null) {
                    broadcastDialog.dispose();
                }
                System.exit(0);
            }
        });
    }

    private void connectToServer() {
        try {
            // Créer un dialogue personnalisé pour l'authentification
            JPanel authPanel = new JPanel(new GridLayout(2, 2, 10, 10));
            authPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
            
            JLabel usernameLabel = new JLabel("Nom d'utilisateur:");
            usernameLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            JTextField usernameField = new JTextField(15);
            usernameField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            
            JLabel passwordLabel = new JLabel("Mot de passe:");
            passwordLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            JPasswordField passwordField = new JPasswordField(15);
            passwordField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            
            authPanel.add(usernameLabel);
            authPanel.add(usernameField);
            authPanel.add(passwordLabel);
            authPanel.add(passwordField);
            
            int option = JOptionPane.showConfirmDialog(
                this,
                authPanel,
                "Authentification - Connexion au serveur",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
            );

            if (option != JOptionPane.OK_OPTION) {
                System.exit(0);
                return;
            }

            username = usernameField.getText().trim();
            String password = new String(passwordField.getPassword()).trim();

            if (username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Le nom d'utilisateur et le mot de passe sont requis!", "Erreur", JOptionPane.ERROR_MESSAGE);
                System.exit(0);
                return;
            }

            setTitle("Chat Client - " + username);

            socket = new Socket("localhost", 5000);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            // Envoyer le nom d'utilisateur puis le mot de passe
            out.println(username);
            out.println(password);

            // Attendre la réponse d'authentification
            String response = in.readLine();
            if (response == null || !response.equals("AUTH_SUCCESS")) {
                String errorMsg = response != null && response.startsWith("ERROR:") 
                    ? response.substring(6) 
                    : "Authentification échouée";
                JOptionPane.showMessageDialog(this, errorMsg, "Erreur d'authentification", JOptionPane.ERROR_MESSAGE);
                socket.close();
                System.exit(0);
                return;
            }

            connected = true;
            statusLabel.setText("[OK] Connecté en tant que: " + username);
            statusLabel.setForeground(Color.WHITE);

            // Start listening thread
            new Thread(this::listenForMessages).start();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Échec de la connexion au serveur: " + e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }

    private void listenForMessages() {
        try {
            String message;
            while (connected && (message = in.readLine()) != null) {
                handleServerMessage(message);
            }
        } catch (IOException e) {
            if (connected) {
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("Connexion perdue: " + e.getMessage());
                    statusLabel.setForeground(Color.RED);
                });
            }
        }
    }

    private void handleServerMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            if (message.startsWith("USERLIST:")) {
                updateUserList(message.substring(9));
            } else if (message.startsWith("MESSAGE:")) {
                String[] parts = message.substring(8).split(":", 2);
                if (parts.length == 2) {
                    String from = parts[0];
                    String msg = parts[1];
                    openChatWindow(from, false);
                    ChatWindow window = chatWindows.get("USER:" + from);
                    if (window != null) {
                        window.addMessage(from, msg, false);
                        // Only bring to front if it's not a file (files show dialog)
                        if (!msg.startsWith("FILE:")) {
                            window.toFront();
                            window.requestFocus();
                        }
                    }
                }
            } else if (message.startsWith("GROUP_MESSAGE:")) {
                String[] parts = message.substring(14).split(":", 3);
                if (parts.length == 3) {
                    String groupName = parts[0];
                    String from = parts[1];
                    String msg = parts[2];
                    openChatWindow(groupName, true);
                    ChatWindow window = chatWindows.get("GROUP:" + groupName);
                    if (window != null) {
                        window.addMessage(from, msg, false);
                        // Only bring to front if it's not a file (files show dialog)
                        if (!msg.startsWith("FILE:")) {
                            window.toFront();
                            window.requestFocus();
                        }
                    }
                }
            } else if (message.startsWith("GROUP_CREATED:")) {
                String groupName = message.substring(14);
                if (!groupListModel.contains(groupName)) {
                    groupListModel.addElement(groupName);
                }
                JOptionPane.showMessageDialog(this, "Groupe '" + groupName + "' créé avec succès!", "Succès", JOptionPane.INFORMATION_MESSAGE);
            } else if (message.startsWith("BROADCAST:")) {
                String[] parts = message.substring(10).split(":", 2);
                if (parts.length == 2) {
                    String from = parts[0];
                    String msg = parts[1];
                    // Ne pas afficher le broadcast si c'est celui que nous avons envoyé
                    // (il est déjà affiché comme "ENVOYÉ" dans la fenêtre)
                    if (!from.equals(username)) {
                        // Afficher le broadcast dans la fenêtre dédiée si elle est ouverte
                        if (broadcastDialog != null && broadcastDialog.isVisible() && broadcastMessageArea != null) {
                            addReceivedBroadcastToDialog(from, msg);
                            broadcastDialog.toFront();
                            broadcastDialog.requestFocus();
                        } else {
                            // Si la fenêtre n'est pas ouverte, l'ouvrir et afficher le message
                            openBroadcastDialog();
                            if (broadcastMessageArea != null) {
                                addReceivedBroadcastToDialog(from, msg);
                            }
                        }
                    }
                }
            } else if (message.startsWith("ERROR:")) {
                String error = message.substring(6);
                JOptionPane.showMessageDialog(this, error, "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void updateUserList(String userListStr) {
        userListModel.clear();
        String[] users = userListStr.split(",");
        for (String user : users) {
            if (!user.isEmpty() && !user.equals(username)) {
                userListModel.addElement(user);
            }
        }
    }

    private void openChatWindow(String chatId, boolean isGroup) {
        String key = (isGroup ? "GROUP:" : "USER:") + chatId;
        ChatWindow window = chatWindows.get(key);
        
        if (window == null) {
            window = new ChatWindow(chatId, isGroup, out);
            window.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    chatWindows.remove(key);
                }
            });
            chatWindows.put(key, window);
        }
        
        window.setVisible(true);
        window.toFront();
        window.requestFocus();
    }

    private void openBroadcastDialog() {
        if (broadcastDialog == null || !broadcastDialog.isVisible()) {
            createBroadcastDialog();
        }
        
        broadcastDialog.setVisible(true);
        broadcastDialog.toFront();
        broadcastDialog.requestFocus();
        if (broadcastInputArea != null) {
            broadcastInputArea.requestFocus();
        }
    }

    private void createBroadcastDialog() {
        broadcastDialog = new JDialog(this, "📢 Fenêtre de Broadcast - " + username, false);
        broadcastDialog.setSize(650, 700);
        broadcastDialog.setLocationRelativeTo(this);

        // Modern color scheme
        Color primaryColor = new Color(251, 146, 60); // Orange
        Color backgroundColor = new Color(249, 250, 251);
        Color messageBgColor = new Color(255, 255, 255);
        Color textColor = new Color(31, 41, 55);

        // Main panel with gradient background
        JPanel mainPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                GradientPaint gradient = new GradientPaint(0, 0, new Color(251, 146, 60, 20), 
                    0, getHeight(), new Color(249, 115, 22, 20));
                g2d.setPaint(gradient);
                g2d.fillRect(0, 0, getWidth(), getHeight());
                g2d.dispose();
            }
        };
        mainPanel.setBackground(backgroundColor);

        // Header panel
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(primaryColor);
        headerPanel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));
        
        JLabel titleLabel = new JLabel("📢 Broadcast - Message à tous les utilisateurs");
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        headerPanel.add(titleLabel, BorderLayout.CENTER);
        
        broadcastStatusLabel = new JLabel("Prêt à diffuser");
        broadcastStatusLabel.setForeground(new Color(255, 255, 255, 200));
        broadcastStatusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        headerPanel.add(broadcastStatusLabel, BorderLayout.SOUTH);
        
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        // Message display area
        broadcastMessageArea = new JTextArea();
        broadcastMessageArea.setEditable(false);
        broadcastMessageArea.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        broadcastMessageArea.setWrapStyleWord(true);
        broadcastMessageArea.setLineWrap(true);
        broadcastMessageArea.setBackground(messageBgColor);
        broadcastMessageArea.setForeground(textColor);
        broadcastMessageArea.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        
        JScrollPane scrollPane = new JScrollPane(broadcastMessageArea);
        scrollPane.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(229, 231, 235), 1),
                "Historique des Broadcasts",
                0, 0,
                new Font("Segoe UI", Font.BOLD, 12),
                textColor
            ),
            BorderFactory.createEmptyBorder(5, 5, 5, 5)
        ));
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        // Input panel
        JPanel inputPanel = new JPanel(new BorderLayout(10, 10));
        inputPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(229, 231, 235), 1),
                "Nouveau Message Broadcast",
                0, 0,
                new Font("Segoe UI", Font.BOLD, 12),
                textColor
            ),
            BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
        inputPanel.setBackground(new Color(255, 255, 255, 240));

        broadcastInputArea = new JTextArea(4, 30);
        broadcastInputArea.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        broadcastInputArea.setWrapStyleWord(true);
        broadcastInputArea.setLineWrap(true);
        broadcastInputArea.setBackground(Color.WHITE);
        broadcastInputArea.setForeground(textColor);
        broadcastInputArea.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(209, 213, 219), 1),
            BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));
        
        // Raccourci Ctrl+Enter pour envoyer
        broadcastInputArea.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, KeyEvent.CTRL_DOWN_MASK), "send");
        broadcastInputArea.getActionMap().put("send", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                sendBroadcastFromDialog();
            }
        });
        
        JScrollPane inputScrollPane = new JScrollPane(broadcastInputArea);
        inputScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        inputScrollPane.setBorder(null);

        // Send button
        JButton sendButton = new JButton("📤 Envoyer Broadcast") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gradient = new GradientPaint(0, 0, primaryColor, 0, getHeight(), new Color(249, 115, 22));
                g2d.setPaint(gradient);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                super.paintComponent(g);
                g2d.dispose();
            }
        };
        sendButton.setPreferredSize(new Dimension(180, 45));
        sendButton.setForeground(Color.WHITE);
        sendButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        sendButton.setFocusPainted(false);
        sendButton.setBorderPainted(false);
        sendButton.setContentAreaFilled(false);
        sendButton.addActionListener(e -> sendBroadcastFromDialog());
        sendButton.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                sendButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
            }
            @Override
            public void mouseExited(MouseEvent e) {
                sendButton.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
            }
        });

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        buttonPanel.setOpaque(false);
        buttonPanel.add(sendButton);

        JPanel inputContainer = new JPanel(new BorderLayout(10, 10));
        inputContainer.setOpaque(false);
        inputContainer.add(inputScrollPane, BorderLayout.CENTER);
        inputContainer.add(buttonPanel, BorderLayout.SOUTH);

        inputPanel.add(inputContainer, BorderLayout.CENTER);

        mainPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(inputPanel, BorderLayout.SOUTH);

        broadcastDialog.add(mainPanel);
        
        // Message d'accueil
        addMessageToBroadcastDialog("Système", "Bienvenue dans la fenêtre de Broadcast!\nVous pouvez envoyer des messages à tous les utilisateurs connectés.\nAppuyez sur Ctrl+Enter pour envoyer rapidement.", false);
    }

    private void sendBroadcastFromDialog() {
        if (broadcastInputArea == null) return;
        
        String message = broadcastInputArea.getText().trim();
        if (message.isEmpty()) {
            JOptionPane.showMessageDialog(broadcastDialog, "Veuillez entrer un message à diffuser!", "Erreur", JOptionPane.ERROR_MESSAGE);
            broadcastInputArea.requestFocus();
            return;
        }

        // Envoyer le broadcast
        out.println("BROADCAST:" + message);
        
        // Ajouter le message à l'historique avec indication qu'il a été envoyé
        addMessageToBroadcastDialog("Vous", message, true);
        
        // Mettre à jour le statut
        if (broadcastStatusLabel != null) {
            java.util.Date now = new java.util.Date();
            broadcastStatusLabel.setText("Message envoyé à " + String.format("%tH:%tM", now, now));
        }
        
        // Vider le champ de saisie
        broadcastInputArea.setText("");
        broadcastInputArea.requestFocus();
    }

    private void addReceivedBroadcastToDialog(String from, String message) {
        addMessageToBroadcastDialog(from, message, false);
    }

    private void addMessageToBroadcastDialog(String sender, String message, boolean isFromMe) {
        if (broadcastMessageArea == null) return;
        
        SwingUtilities.invokeLater(() -> {
            java.util.Date now = new java.util.Date();
            String timestamp = String.format("%tH:%tM:%tS", now, now, now);
            String displayName = isFromMe ? "Vous" : sender;
            String prefix = isFromMe ? "📤 [ENVOYÉ]" : "📥 [REÇU]";
            
            String formattedMessage = String.format("[%s] %s %s\n%s\n\n", 
                timestamp, prefix, displayName, message);
            broadcastMessageArea.append(formattedMessage);
            broadcastMessageArea.setCaretPosition(broadcastMessageArea.getDocument().getLength());
        });
    }

    private void createGroup() {
        String groupName = groupNameField.getText().trim();
        if (groupName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Veuillez entrer un nom de groupe!", "Erreur", JOptionPane.ERROR_MESSAGE);
            return;
        }
        out.println("CREATE_GROUP:" + groupName);
        groupNameField.setText("");
    }

    private void joinGroup() {
        String groupName = groupNameField.getText().trim();
        if (groupName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Veuillez entrer un nom de groupe!", "Erreur", JOptionPane.ERROR_MESSAGE);
            return;
        }
        out.println("JOIN_GROUP:" + groupName);
        if (!groupListModel.contains(groupName)) {
            groupListModel.addElement(groupName);
        }
        groupNameField.setText("");
    }


    private void disconnect() {
        connected = false;
        try {
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            new ChatClient().setVisible(true);
        });
    }
}
