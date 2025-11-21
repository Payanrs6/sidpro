import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.file.Files;
import java.util.Base64;
import java.util.Date;

public class ChatWindow extends JFrame {
    private String chatId;
    private boolean isGroup;
    private PrintWriter out;
    private JTextArea messageArea;
    private JTextField messageField;
    private JButton sendButton;
    private JButton fileButton;
    private JButton emojiButton;
    private JDialog emojiDialog;

    public ChatWindow(String chatId, boolean isGroup, PrintWriter out) {
        this.chatId = chatId;
        this.isGroup = isGroup;
        this.out = out;
        initializeUI();
    }

    private void initializeUI() {
        String title = isGroup ? "Groupe: " + chatId : "Chat avec " + chatId;
        setTitle(title);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(550, 650);
        setLocationRelativeTo(null);

        // Modern color scheme
        Color primaryColor = new Color(99, 102, 241); // Indigo
        Color backgroundColor = new Color(249, 250, 251); // Light gray
        Color messageBgColor = new Color(255, 255, 255);
        Color myMessageColor = new Color(99, 102, 241);
        Color otherMessageColor = new Color(243, 244, 246);
        Color textColor = new Color(31, 41, 55);

        // Main panel with gradient background
        JPanel mainPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                GradientPaint gradient = new GradientPaint(0, 0, new Color(99, 102, 241, 15), 
                    0, getHeight(), new Color(139, 92, 246, 15));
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
        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        headerPanel.add(titleLabel, BorderLayout.CENTER);
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        // Message display area with modern styling
        messageArea = new JTextArea() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(messageBgColor);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                super.paintComponent(g);
                g2d.dispose();
            }
        };
        messageArea.setEditable(false);
        // Utiliser une police qui supporte les emojis pour la zone de messages
        Font messageFont = findEmojiFont("😊"); // Tester avec un emoji simple
        if (messageFont.getFamily().equals("Dialog")) {
            // Si aucune police emoji n'est trouvée, utiliser Segoe UI
            messageFont = new Font("Segoe UI", Font.PLAIN, 13);
        } else {
            messageFont = new Font(messageFont.getFamily(), Font.PLAIN, 13);
        }
        messageArea.setFont(messageFont);
        messageArea.setWrapStyleWord(true);
        messageArea.setLineWrap(true);
        messageArea.setBackground(messageBgColor);
        messageArea.setForeground(textColor);
        messageArea.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        
        JScrollPane scrollPane = new JScrollPane(messageArea);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setBackground(new Color(0, 0, 0, 0));

        // Input panel with modern design
        JPanel inputPanel = new JPanel(new BorderLayout(10, 0));
        inputPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        inputPanel.setBackground(new Color(255, 255, 255, 240));
        inputPanel.setOpaque(true);

        messageField = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(getBackground());
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                super.paintComponent(g);
                g2d.dispose();
            }
        };
        // Utiliser une police qui supporte les emojis pour le champ de saisie
        Font inputFont = findEmojiFont("😊");
        if (inputFont.getFamily().equals("Dialog")) {
            inputFont = new Font("Segoe UI", Font.PLAIN, 13);
        } else {
            inputFont = new Font(inputFont.getFamily(), Font.PLAIN, 13);
        }
        messageField.setFont(inputFont);
        messageField.setBackground(Color.WHITE);
        messageField.setForeground(textColor);
        messageField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(209, 213, 219), 1),
            BorderFactory.createEmptyBorder(10, 15, 10, 15)
        ));
        messageField.addActionListener(e -> sendMessage());

        // Buttons panel with modern design
        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttonsPanel.setOpaque(false);
        
        // File button with modern style
        fileButton = createStyledButton("[F]", "Envoyer un fichier", new Color(139, 92, 246));
        fileButton.addActionListener(e -> sendFile());
        
        // Emoji button with modern style
        emojiButton = createStyledButton("😊", "Insérer un emoji", new Color(236, 72, 153));
        emojiButton.addActionListener(e -> showEmojiPicker());
        
        buttonsPanel.add(fileButton);
        buttonsPanel.add(emojiButton);
        
        // Send button with modern gradient style
        sendButton = new JButton("Envoyer") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gradient = new GradientPaint(0, 0, primaryColor, 0, getHeight(), new Color(139, 92, 246));
                g2d.setPaint(gradient);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                super.paintComponent(g);
                g2d.dispose();
            }
        };
        sendButton.setPreferredSize(new Dimension(100, 40));
        sendButton.setForeground(Color.WHITE);
        sendButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        sendButton.setFocusPainted(false);
        sendButton.setBorderPainted(false);
        sendButton.setContentAreaFilled(false);
        sendButton.addActionListener(e -> sendMessage());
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

        JPanel buttonPanel = new JPanel(new BorderLayout(8, 0));
        buttonPanel.setOpaque(false);
        buttonPanel.add(buttonsPanel, BorderLayout.WEST);
        buttonPanel.add(sendButton, BorderLayout.EAST);

        inputPanel.add(messageField, BorderLayout.CENTER);
        inputPanel.add(buttonPanel, BorderLayout.EAST);

        mainPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(inputPanel, BorderLayout.SOUTH);

        add(mainPanel);

        // Focus on message field when window opens
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                messageField.requestFocus();
            }
        });
    }

    public void addMessage(String sender, String message, boolean isFromMe) {
        SwingUtilities.invokeLater(() -> {
            String timestamp = String.format("%tH:%tM", new Date(), new Date());
            String displayName = isFromMe ? "Vous" : sender;
            
            // Check if it's a file message
            if (message.startsWith("FILE:")) {
                try {
                    String[] fileParts = message.substring(5).split(":", 3);
                    if (fileParts.length == 3) {
                        String fileName = fileParts[0];
                        String fileSize = fileParts[1];
                        String fileData = fileParts[2];
                        String formattedMessage = String.format("[%s] %s\n[FICHIER] %s (%s)\n\n", 
                            timestamp, displayName, fileName, formatFileSize(Long.parseLong(fileSize)));
                        messageArea.append(formattedMessage);
                        messageArea.setCaretPosition(messageArea.getDocument().getLength());
                        
                        // Ask if user wants to save the file
                        if (!isFromMe) {
                            int option = JOptionPane.showConfirmDialog(this,
                                "Voulez-vous enregistrer le fichier: " + fileName + "?",
                                "Fichier reçu",
                                JOptionPane.YES_NO_OPTION);
                            if (option == JOptionPane.YES_OPTION) {
                                saveFile(fileName, fileData);
                            }
                        }
                    } else {
                        // Invalid file format, show as regular message
                        String formattedMessage = String.format("[%s] %s\n%s\n\n", timestamp, displayName, message);
                        messageArea.append(formattedMessage);
                    }
                } catch (Exception e) {
                    // Error parsing file, show as regular message
                    String formattedMessage = String.format("[%s] %s\n%s\n\n", timestamp, displayName, message);
                    messageArea.append(formattedMessage);
                }
            } else {
                // Regular text message with modern formatting
                String formattedMessage = String.format("[%s] %s\n%s\n\n", timestamp, displayName, message);
                messageArea.append(formattedMessage);
            }
            
            messageArea.setCaretPosition(messageArea.getDocument().getLength());
        });
    }
    
    private String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.2f KB", bytes / 1024.0);
        return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
    }
    
    private void saveFile(String fileName, String base64Data) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setSelectedFile(new File(fileName));
        int result = fileChooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            try {
                File file = fileChooser.getSelectedFile();
                byte[] fileBytes = Base64.getDecoder().decode(base64Data);
                Files.write(file.toPath(), fileBytes);
                JOptionPane.showMessageDialog(this, "Fichier enregistré avec succès!", "Succès", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "Erreur lors de l'enregistrement: " + e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void sendMessage() {
        String message = messageField.getText().trim();
        if (message.isEmpty()) {
            return;
        }

        if (isGroup) {
            out.println("GROUP_SEND:" + chatId + ":" + message);
        } else {
            out.println("SEND:" + chatId + ":" + message);
        }

        addMessage("Vous", message, true);
        messageField.setText("");
        messageField.requestFocus();
    }
    
    private void sendFile() {
        JFileChooser fileChooser = new JFileChooser();
        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            try {
                byte[] fileBytes = Files.readAllBytes(file.toPath());
                String base64Data = Base64.getEncoder().encodeToString(fileBytes);
                String fileName = file.getName();
                String fileSize = String.valueOf(file.length());
                String fileMessage = "FILE:" + fileName + ":" + fileSize + ":" + base64Data;
                
                if (isGroup) {
                    out.println("GROUP_SEND:" + chatId + ":" + fileMessage);
                } else {
                    out.println("SEND:" + chatId + ":" + fileMessage);
                }
                
                addMessage("Vous", fileMessage, true);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "Erreur lors de la lecture du fichier: " + e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void showEmojiPicker() {
        if (emojiDialog == null) {
            emojiDialog = new JDialog(this, "Sélectionner un emoji", false);
            emojiDialog.setSize(400, 350);
            emojiDialog.setLocationRelativeTo(this);
            emojiDialog.getContentPane().setBackground(new Color(249, 250, 251));
            
            // Calculer le nombre de lignes nécessaires
            int cols = 8;
            JPanel emojiPanel = new JPanel(new GridLayout(0, cols, 8, 8)); // 0 lignes = auto-calcul
            emojiPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
            emojiPanel.setBackground(Color.WHITE);
            
            // Vrais emojis Unicode - variés et expressifs
            String[] emojis = {
                "😊", "😃", "😄", "😁", "😆", "😅", "😂", "🤣",
                "😍", "🥰", "😘", "😗", "😙", "😚", "😋", "😛",
                "😝", "😜", "🤪", "🤨", "🧐", "🤓", "😎", "🤩",
                "🥳", "😏", "😒", "😞", "😔", "😟", "😕", "🙁",
                "☹️", "😣", "😖", "😫", "😩", "🥺", "😢", "😭",
                "😤", "😠", "😡", "🤬", "🤯", "😳", "🥵", "🥶",
                "😱", "😨", "😰", "😥", "😓", "🤗", "🤔", "🤭",
                "🤫", "🤥", "😶", "😐", "😑", "😬", "🙄", "😯",
                "😦", "😧", "😮", "😲", "🥱", "😴", "🤤", "😪",
                "😵", "🤐", "🥴", "🤢", "🤮", "🤧", "😷", "🤒",
                "🤕", "🤑", "🤠", "😈", "👿", "👹", "👺", "🤡",
                "💩", "👻", "💀", "☠️", "👽", "👾", "🤖", "🎃",
                "😺", "😸", "😹", "😻", "😼", "😽", "🙀", "😿",
                "😾", "👋", "🤚", "🖐️", "✋", "🖖", "👌", "🤏",
                "✌️", "🤞", "🤟", "🤘", "🤙", "👈", "👉", "👆",
                "🖕", "👇", "☝️", "👍", "👎", "✊", "👊", "🤛",
                "🤜", "👏", "🙌", "👐", "🤲", "🤝", "🙏", "✍️",
                "💪", "🦾", "🦿", "🦵", "🦶", "👂", "🦻", "👃",
                "🧠", "🦷", "🦴", "👀", "👁️", "👅", "👄", "💋",
                "💘", "💝", "💖", "💗", "💓", "💞", "💕", "💟",
                "❣️", "💔", "❤️", "🧡", "💛", "💚", "💙", "💜",
                "🖤", "🤍", "🤎", "💯", "💢", "💥", "💫", "💦",
                "💨", "🕳️", "💣", "💬", "👁️‍🗨️", "🗨️", "🗯️", "💭",
                "💤", "👋", "🤚", "🖐️", "✋", "🖖", "🤞", "🤟"
            };
            
            for (String emoji : emojis) {
                JButton emojiBtn = new JButton(emoji) {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2d = (Graphics2D) g.create();
                        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        if (getModel().isRollover()) {
                            g2d.setColor(new Color(99, 102, 241, 30));
                            g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                        }
                        super.paintComponent(g);
                        g2d.dispose();
                    }
                };
                // Détection améliorée de police pour les emojis
                Font emojiFont = findEmojiFont(emoji);
                emojiBtn.setFont(emojiFont);
                emojiBtn.setPreferredSize(new Dimension(40, 40));
                emojiBtn.setFocusPainted(false);
                emojiBtn.setBorderPainted(false);
                emojiBtn.setContentAreaFilled(false);
                emojiBtn.setBackground(Color.WHITE);
                emojiBtn.addActionListener(e -> {
                    messageField.setText(messageField.getText() + emoji);
                    messageField.requestFocus();
                    emojiDialog.setVisible(false);
                });
                emojiBtn.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        emojiBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
                    }
                    @Override
                    public void mouseExited(MouseEvent e) {
                        emojiBtn.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
                    }
                });
                emojiPanel.add(emojiBtn);
            }
            
            JScrollPane scrollPane = new JScrollPane(emojiPanel);
            emojiDialog.add(scrollPane);
        }
        
        emojiDialog.setVisible(true);
        emojiDialog.toFront();
    }

    private Font findEmojiFont(String emoji) {
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        String[] availableFonts = ge.getAvailableFontFamilyNames();
        
        // Liste de polices à essayer dans l'ordre de préférence
        String[] preferredFonts = {
            "Segoe UI Emoji", 
            "Segoe UI Symbol",
            "Apple Color Emoji", 
            "Noto Color Emoji", 
            "Symbola",
            "DejaVu Sans",
            "Arial Unicode MS",
            "Lucida Sans Unicode",
            "MS Gothic",
            "Malgun Gothic"
        };
        
        // Essayer d'abord les polices préférées
        for (String fontName : preferredFonts) {
            for (String available : availableFonts) {
                if (available.equalsIgnoreCase(fontName)) {
                    try {
                        Font testFont = new Font(fontName, Font.PLAIN, 24);
                        // Vérifier si la police peut afficher l'emoji (tester tous les caractères)
                        boolean canDisplay = true;
                        for (int i = 0; i < emoji.length(); i++) {
                            char c = emoji.charAt(i);
                            if (Character.isSurrogate(c)) {
                                // Gérer les paires de substitution pour les emojis complexes
                                if (i + 1 < emoji.length()) {
                                    int codePoint = Character.toCodePoint(c, emoji.charAt(i + 1));
                                    if (!testFont.canDisplay(codePoint)) {
                                        canDisplay = false;
                                        break;
                                    }
                                    i++; // Skip next char
                                }
                            } else {
                                if (!testFont.canDisplay(c)) {
                                    canDisplay = false;
                                    break;
                                }
                            }
                        }
                        if (canDisplay) {
                            return testFont;
                        }
                    } catch (Exception e) {
                        // Continuer avec la prochaine police
                    }
                }
            }
        }
        
        // Si aucune police spécifique ne fonctionne, chercher dans toutes les polices disponibles
        for (String fontName : availableFonts) {
            String lower = fontName.toLowerCase();
            if (lower.contains("emoji") || lower.contains("symbol") || 
                lower.contains("noto") || lower.contains("unicode")) {
                try {
                    Font testFont = new Font(fontName, Font.PLAIN, 24);
                    if (testFont.canDisplay(emoji.charAt(0))) {
                        return testFont;
                    }
                } catch (Exception e) {
                    // Continuer
                }
            }
        }
        
        // Dernière option : utiliser la police système par défaut avec taille plus grande
        return new Font(Font.DIALOG, Font.PLAIN, 24);
    }

    private JButton createStyledButton(String text, String tooltip, Color color) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isPressed()) {
                    g2d.setColor(color.darker());
                } else if (getModel().isRollover()) {
                    g2d.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 200));
                } else {
                    g2d.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 150));
                }
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                super.paintComponent(g);
                g2d.dispose();
            }
        };
        button.setToolTipText(tooltip);
        button.setPreferredSize(new Dimension(45, 40));
        button.setFont(new Font("Segoe UI", Font.PLAIN, 18));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setForeground(Color.WHITE);
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                button.setCursor(new Cursor(Cursor.HAND_CURSOR));
            }
            @Override
            public void mouseExited(MouseEvent e) {
                button.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
            }
        });
        return button;
    }

    public String getChatId() {
        return chatId;
    }

    public boolean isGroup() {
        return isGroup;
    }
}

