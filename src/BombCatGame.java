import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

public class BombCatGame extends JFrame {
    // Game data
    private ArrayList<Integer> cards;
    private ArrayList<Integer> playerCards;
    private ArrayList<Integer> computerCards;

    // Color scheme
    private final Color PRIMARY_COLOR = new Color(41, 128, 185);
    private final Color SECONDARY_COLOR = new Color(52, 152, 219);
    private final Color DANGER_COLOR = new Color(231, 76, 60);
    private final Color SUCCESS_COLOR = new Color(46, 204, 113);
    private final Color WARNING_COLOR = new Color(241, 196, 15);
    private final Color BACKGROUND_COLOR = new Color(245, 245, 245);
    private final Color CARD_BACKGROUND = new Color(255, 255, 255);
    private final Color GREY = new Color(100, 100, 100);

    // UI components
    private GameLogPanel gameLog;
    private JLabel statusLabel;
    private JLabel bombProbabilityLabel;
    private JLabel cardsRemainingLabel;
    private JProgressBar bombProgressBar;
    private JPanel playerCardsPanel;
    private JPanel computerCardsPanel;
    private JButton drawCardButton;
    private JButton useKitButton;
    private JButton useSkipButton;
    private JButton usePredictButton;

    public BombCatGame() {
        super("🐱 BombCat Game 💣");
        initializeGame();
        setupUI();
        startGame();
    }

    private void initializeGame() {
        playerCards = new ArrayList<>();
        computerCards = new ArrayList<>();

        // Initialize cards: 0=BombCat, 1=Kit, 2=Skip, 3=Predict
        cards = new ArrayList<>();
        // Add cards
        for (int i = 0; i < 5; i++) cards.add(1);  // Kit cards
        for (int i = 0; i < 5; i++) cards.add(2);  // Skip cards
        for (int i = 0; i < 8; i++) cards.add(3);  // Predict cards
        for (int i = 0; i < 7; i++) cards.add(0);  // BombCat cards

        // Shuffle cards
        Collections.shuffle(cards);
        while (cards.get(0) == 0)
        {
            Collections.shuffle(cards);
        }
        for (int i = 0; i < cards.size()-1; i++)
        {
            System.out.print(cards.get(i) + ", ");
        }
        // Give initial cards to players
        playerCards.add(1);  // Kit card
        playerCards.add(2);  // Skip card
        computerCards.add(1);
        computerCards.add(2);
    }

    private void setupUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 800);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(BACKGROUND_COLOR);

        // Title panel
        JPanel titlePanel = createTitlePanel();
        add(titlePanel, BorderLayout.NORTH);

        // Game info panel
        JPanel infoPanel = createInfoPanel();
        add(infoPanel, BorderLayout.NORTH);

        // Center area - Game log and cards area
        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.setBackground(BACKGROUND_COLOR);
        centerPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        // Game log
        gameLog = new GameLogPanel();
        centerPanel.add(gameLog, BorderLayout.CENTER);

        // Cards display area
        JPanel cardsPanel = new JPanel(new GridLayout(2, 1, 10, 10));
        cardsPanel.setBackground(BACKGROUND_COLOR);

        // Computer cards
        JPanel computerPanel = createPlayerPanel("Computer's Cards", true);
        computerCardsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        computerCardsPanel.setBackground(BACKGROUND_COLOR);
        computerPanel.add(computerCardsPanel, BorderLayout.CENTER);
        cardsPanel.add(computerPanel);

        // Player cards
        JPanel playerPanel = createPlayerPanel("Your Cards", false);
        playerCardsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        playerCardsPanel.setBackground(BACKGROUND_COLOR);
        playerPanel.add(playerCardsPanel, BorderLayout.CENTER);
        cardsPanel.add(playerPanel);

        centerPanel.add(cardsPanel, BorderLayout.SOUTH);
        add(centerPanel, BorderLayout.CENTER);

        // Action buttons panel
        JPanel buttonPanel = createButtonPanel();
        add(buttonPanel, BorderLayout.SOUTH);

        updateCardsDisplay();
    }

    private JPanel createTitlePanel() {
        JPanel panel = new JPanel();
        panel.setBackground(PRIMARY_COLOR);
        panel.setBorder(new EmptyBorder(10, 20, 10, 20));

        JLabel title = new JLabel("💣 BombCat Game 🐱");
        title.setFont(new Font("Arial", Font.BOLD, 28));
        title.setForeground(Color.WHITE);

        panel.add(title);
        return panel;
    }

    private JPanel createInfoPanel() {
        JPanel panel = new JPanel(new GridLayout(2, 1, 5, 5));
        panel.setBackground(BACKGROUND_COLOR);
        panel.setBorder(new EmptyBorder(10, 20, 10, 20));

        // Status label
        statusLabel = new JLabel("Your Turn", SwingConstants.CENTER);
        statusLabel.setFont(new Font("Arial", Font.BOLD, 18));
        statusLabel.setForeground(PRIMARY_COLOR);

        // Info sub-panel
        JPanel infoSubPanel = new JPanel(new GridLayout(1, 2, 20, 0));
        infoSubPanel.setBackground(BACKGROUND_COLOR);

        // Bomb probability
        JPanel bombPanel = new JPanel(new BorderLayout(5, 5));
        bombPanel.setBackground(BACKGROUND_COLOR);

        bombProbabilityLabel = new JLabel("Bomb Probability: 0%");
        bombProbabilityLabel.setFont(new Font("Arial", Font.PLAIN, 14));

        bombProgressBar = new JProgressBar(0, 100);
        bombProgressBar.setForeground(DANGER_COLOR);
        bombProgressBar.setStringPainted(true);

        bombPanel.add(bombProbabilityLabel, BorderLayout.NORTH);
        bombPanel.add(bombProgressBar, BorderLayout.CENTER);

        // Cards remaining
        JPanel cardsPanel = new JPanel(new BorderLayout());
        cardsPanel.setBackground(BACKGROUND_COLOR);

        cardsRemainingLabel = new JLabel("Cards Remaining: " + cards.size());
        cardsRemainingLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        cardsRemainingLabel.setHorizontalAlignment(SwingConstants.CENTER);

        cardsPanel.add(cardsRemainingLabel, BorderLayout.CENTER);

        infoSubPanel.add(bombPanel);
        infoSubPanel.add(cardsPanel);

        panel.add(statusLabel);
        panel.add(infoSubPanel);

        return panel;
    }

    private JPanel createPlayerPanel(String title, boolean isComputer) {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBackground(BACKGROUND_COLOR);
        panel.setBorder(new EmptyBorder(5, 10, 5, 10));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        titleLabel.setForeground(isComputer ? DANGER_COLOR : PRIMARY_COLOR);

        panel.add(titleLabel, BorderLayout.NORTH);
        return panel;
    }

    private JPanel createButtonPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        panel.setBackground(BACKGROUND_COLOR);
        panel.setBorder(new EmptyBorder(10, 20, 20, 20));

        drawCardButton = createStyledButton("Draw Card", PRIMARY_COLOR);
        useKitButton = createStyledButton("Use Kit", SUCCESS_COLOR);
        useSkipButton = createStyledButton("Use Skip", WARNING_COLOR);
        usePredictButton = createStyledButton("Use Predict", SECONDARY_COLOR);

        drawCardButton.addActionListener(e -> playerDrawsCard());
        useKitButton.addActionListener(e -> useKit());
        useSkipButton.addActionListener(e -> useSkip());
        usePredictButton.addActionListener(e -> usePredict());

        panel.add(drawCardButton);
        panel.add(useKitButton);
        panel.add(useSkipButton);
        panel.add(usePredictButton);

        return panel;
    }

    private JButton createStyledButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setFont(new Font("Arial", Font.BOLD, 14));
        button.setPreferredSize(new Dimension(120, 40));
        button.setBackground(color);
        button.setForeground(Color.BLACK);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(5, 15, 5, 15));

        // Hover effect
        button.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                button.setBackground(color.brighter());
            }
            public void mouseExited(MouseEvent e) {
                button.setBackground(color);
            }
        });

        return button;
    }

    private void startGame() {
        gameLog.addMessage("Game started! Welcome to BombCat Game!", GameLogPanel.MessageType.INFO);
        gameLog.addMessage("Your turn begins", GameLogPanel.MessageType.NORMAL);
        updateGameInfo();
    }

    private void playerDrawsCard() {
        if (cards.isEmpty()) {
            endGame("No cards left! It's a draw!");
            return;
        }

        int card = cards.remove(0);
        playerCards.add(card);

        updateGameInfo();
        updateCardsDisplay();

        switch (card) {
            case 0:
                gameLog.addMessage("You drew a BombCat!", GameLogPanel.MessageType.DANGER);
                if (hasBombCat(playerCards)) {
                    if (playerCards.contains(1)) {
                        playerCards.remove(Integer.valueOf(1));
                        playerCards.remove(Integer.valueOf(0));
                        gameLog.addMessage("You used a Kit to defuse the BombCat!", GameLogPanel.MessageType.INFO);
                    } else {
                        gameLog.addMessage("You doesn't have a Kit! BOOM!", GameLogPanel.MessageType.DANGER);
                        endGame("You exploded! Computer win");
                        return;
                    }
                }
                break;
            case 1:
                gameLog.addMessage("You drew a Kit card!", GameLogPanel.MessageType.SUCCESS);
                break;
            case 2:
                gameLog.addMessage("You drew a Skip card!", GameLogPanel.MessageType.SPECIAL);
                break;
            case 3:
                gameLog.addMessage("You drew a Predict card!", GameLogPanel.MessageType.SPECIAL);
                break;
        }

        if (cards.isEmpty()) {
            endGame("No cards left! It's a draw!");
            return;
        }

        // Computer's turn
        computerTurn();
    }

    private void useKit() {
        if (playerCards.contains(1)) {
            playerCards.remove(Integer.valueOf(1));
            if (playerCards.contains(0)) {
                playerCards.remove(Integer.valueOf(0));
                gameLog.addMessage("You used a Kit to defuse a BombCat!", GameLogPanel.MessageType.SUCCESS);
            } else {
                gameLog.addMessage("You cannot used Kit, there is no BombCat", GameLogPanel.MessageType.WARNING);
                playerCards.add(Integer.valueOf(1));
            }
        } else {
            gameLog.addMessage("You don't have any Kit cards!", GameLogPanel.MessageType.WARNING);
        }
        updateCardsDisplay();
    }

    private void useSkip() {
        if (playerCards.contains(2)) {
            playerCards.remove(Integer.valueOf(2));
            gameLog.addMessage("You used a Skip card! Computer's turn is skipped", GameLogPanel.MessageType.SPECIAL);
            updateCardsDisplay();
            computerTurn();
        } else {
            gameLog.addMessage("You don't have any Skip cards!", GameLogPanel.MessageType.WARNING);
        }
    }

    private void usePredict() {
        if (playerCards.contains(3)) {
            playerCards.remove(Integer.valueOf(3));
            if (!cards.isEmpty()) {
                String nextCard = "";
                switch (cards.get(0)) {
                    case 0: nextCard =  "[BombCat]"; break;
                    case 1: nextCard =  "[Kit]"; break;
                    case 2: nextCard =  "[Skip]"; break;
                    case 3: nextCard =  "[Predict]"; break;
                }
                gameLog.addMessage("You used Predict! Next card is: " + nextCard, GameLogPanel.MessageType.SPECIAL);
            } else {
                gameLog.addMessage("You used Predict, but there are no more cards!", GameLogPanel.MessageType.WARNING);
            }
            updateCardsDisplay();
        } else {
            gameLog.addMessage("You don't have any Predict cards!", GameLogPanel.MessageType.WARNING);
        }
    }

    private void computerTurn() {
        setButtonsEnabled(false);
        statusLabel.setText("Computer's Turn");
        gameLog.addMessage("Computer is thinking...", GameLogPanel.MessageType.INFO);

        // Simulate computer thinking
        Timer timer = new Timer(2000, e -> {
            computerAI();
            setButtonsEnabled(true);
            statusLabel.setText("Your Turn");
            gameLog.addMessage("Your turn begins", GameLogPanel.MessageType.INFO);
        });
        timer.setRepeats(false);
        timer.start();
    }

    private void computerAI() {
        // Simple AI logic
        if (computerCards.contains(3)) { // Use Predict if available
            computerCards.remove(Integer.valueOf(3));
            if (!cards.isEmpty()) {
                String nextCard = "";
                switch (cards.get(0)) {
                    case 0: nextCard =  "[BombCat]"; break;
                    case 1: nextCard =  "[Kit]"; break;
                    case 2: nextCard =  "[Skip]"; break;
                    case 3: nextCard =  "[Predict]"; break;
                }
                gameLog.addMessage("Computer used Predict! Next card is: " + nextCard, GameLogPanel.MessageType.INFO);
                if (cards.getFirst().equals(0)) {
                    if(computerCards.contains(2)) {
                        computerCards.remove(Integer.valueOf(2));
                        gameLog.addMessage("Computer used a Skip card!", GameLogPanel.MessageType.INFO);
                        return;
                    }
                }
                int card = cards.remove(0);
                computerCards.add(card);

                switch (card) {
                    case 0:
                        gameLog.addMessage("Computer drew a BombCat!", GameLogPanel.MessageType.DANGER);
                        if (hasBombCat(computerCards)) {
                            if (computerCards.contains(1)) {
                                computerCards.remove(Integer.valueOf(1));
                                computerCards.remove(Integer.valueOf(0));
                                gameLog.addMessage("Computer used a Kit to defuse the BombCat!", GameLogPanel.MessageType.INFO);
                            } else {
                                gameLog.addMessage("Computer doesn't have a Kit! BOOM!", GameLogPanel.MessageType.DANGER);
                                endGame("Computer exploded! You win!");
                                return;
                            }
                        }
                        break;
                    case 1:
                        gameLog.addMessage("Computer drew a Kit card", GameLogPanel.MessageType.INFO);
                        break;
                    case 2:
                        gameLog.addMessage("Computer drew a Skip card", GameLogPanel.MessageType.INFO);
                        break;
                    case 3:
                        gameLog.addMessage("Computer drew a Predict card", GameLogPanel.MessageType.INFO);
                        break;
                }
            }
        } else if (computerCards.contains(2) && new Random().nextBoolean()) { // Sometimes use Skip
            computerCards.remove(Integer.valueOf(2));
            gameLog.addMessage("Computer used a Skip card!", GameLogPanel.MessageType.INFO);
        } else { // Draw a card
            if (cards.isEmpty()) {
                endGame("No cards left! It's a draw!");
                return;
            }

            int card = cards.remove(0);
            computerCards.add(card);

            switch (card) {
                case 0:
                    gameLog.addMessage("Computer drew a BombCat!", GameLogPanel.MessageType.DANGER);
                    if (hasBombCat(computerCards)) {
                        if (computerCards.contains(1)) {
                            computerCards.remove(Integer.valueOf(1));
                            computerCards.remove(Integer.valueOf(0));
                            gameLog.addMessage("Computer used a Kit to defuse the BombCat!", GameLogPanel.MessageType.INFO);
                        } else {
                            gameLog.addMessage("Computer doesn't have a Kit! BOOM!", GameLogPanel.MessageType.DANGER);
                            endGame("Computer exploded! You win!");
                            return;
                        }
                    }
                    break;
                case 1:
                    gameLog.addMessage("Computer drew a Kit card", GameLogPanel.MessageType.INFO);
                    break;
                case 2:
                    gameLog.addMessage("Computer drew a Skip card", GameLogPanel.MessageType.INFO);
                    break;
                case 3:
                    gameLog.addMessage("Computer drew a Predict card", GameLogPanel.MessageType.INFO);
                    break;
            }
        }

        updateGameInfo();
        updateCardsDisplay();

        if (cards.isEmpty()) {
            endGame("No cards left! It's a draw!");
        }
    }

    private void endGame(String message) {
        gameLog.addMessage("Game Over: " + message, GameLogPanel.MessageType.INFO);
        setButtonsEnabled(false);

        int response = JOptionPane.showOptionDialog(this,
                message + "\nWould you like to play again?",
                "Game Over",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                new Object[]{"Play Again", "Exit"},
                "Play Again");

        if (response == JOptionPane.YES_OPTION) {
            initializeGame();
            updateGameInfo();
            updateCardsDisplay();
            gameLog.clearLog();
            gameLog.addMessage("New game started!", GameLogPanel.MessageType.INFO);
            gameLog.addMessage("Your turn begins", GameLogPanel.MessageType.NORMAL);
            setButtonsEnabled(true);
        } else {
            System.exit(0);
        }
    }

    private void updateGameInfo() {
        double bombProbability = calculateBombProbability();
        bombProbabilityLabel.setText("Bomb Probability: " + String.format("%.1f", bombProbability) + "%");
        bombProgressBar.setValue((int) bombProbability);
        cardsRemainingLabel.setText("Cards Remaining: " + cards.size());
    }

    private double calculateBombProbability() {
        if (cards.isEmpty()) return 0;

        int bombCount = 0;
        for (int card : cards) {
            if (card == 0) bombCount++;
        }

        return (double) bombCount / cards.size() * 100;
    }

    private void updateCardsDisplay() {
        playerCardsPanel.removeAll();
        computerCardsPanel.removeAll();

        // Display player's cards
        for (int card : playerCards) {
            JPanel cardPanel = createCardPanel(card, false);
            playerCardsPanel.add(cardPanel);
        }

        // Display computer's cards (face down)
        for (int card : computerCards) {
            JPanel cardPanel = createCardPanel(card, false);
            computerCardsPanel.add(cardPanel);
        }

        playerCardsPanel.revalidate();
        playerCardsPanel.repaint();
        computerCardsPanel.revalidate();
        computerCardsPanel.repaint();
    }

    private JPanel createCardPanel(int cardType, boolean faceDown) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setPreferredSize(new Dimension(80, 120));
        panel.setBackground(BACKGROUND_COLOR);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0, 0, 0), 2),
                BorderFactory.createEmptyBorder(5, 5, 5, 5)
        ));

        JLabel label = new JLabel("", SwingConstants.CENTER);
        label.setFont(new Font("Arial", Font.BOLD, 16));
        label.setOpaque(true);
        label.setPreferredSize(new Dimension(70, 110));

        if (faceDown) {
            label.setBackground(new Color(100, 100, 150));
            label.setForeground(Color.WHITE);
            label.setText("?");
        } else {
            switch (cardType) {
                case 0: // BombCat
                    label.setBackground(DANGER_COLOR);
                    label.setForeground(Color.WHITE);
                    label.setText("[Bomb]");
                    break;
                case 1: // Kit
                    label.setBackground(SUCCESS_COLOR);
                    label.setForeground(Color.WHITE);
                    label.setText( "[Kit]");
                    break;
                case 2: // Skip
                    label.setBackground(WARNING_COLOR);
                    label.setForeground(Color.BLACK);
                    label.setText( "[Skip]");
                    break;
                case 3: // Predict
                    label.setBackground(SECONDARY_COLOR);
                    label.setForeground(Color.WHITE);
                    label.setText( "[Predict]");
                    break;
            }
        }

        panel.add(label, BorderLayout.CENTER);
        return panel;
    }

    private boolean hasBombCat(ArrayList<Integer> cards) {
        return cards.contains(0);
    }

    private void setButtonsEnabled(boolean enabled) {
        drawCardButton.setEnabled(enabled);
        useKitButton.setEnabled(enabled);
        useSkipButton.setEnabled(enabled);
        usePredictButton.setEnabled(enabled);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            new BombCatGame().setVisible(true);
        });
    }
}

class GameLogPanel extends JPanel {
    private JPanel logContainer;
    private JScrollPane scrollPane;
    private Timer autoScrollTimer;
    private Color[] messageColors = {
            new Color(52, 152, 219),   // INFO - Blue
            new Color(46, 204, 113),   // SUCCESS - Green
            new Color(231, 76, 60),    // DANGER - Red
            new Color(241, 196, 15),   // WARNING - Yellow
            new Color(155, 89, 182),   // SPECIAL - Purple
            new Color(52, 73, 94)      // NORMAL - Dark gray
    };

    public GameLogPanel() {
        setLayout(new BorderLayout());
        setBackground(new Color(245, 245, 245));
        setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        // Title
        JLabel titleLabel = new JLabel("Game Log");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        titleLabel.setForeground(new Color(52, 73, 94));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        add(titleLabel, BorderLayout.NORTH);

        // Log container
        logContainer = new JPanel();
        logContainer.setLayout(new BoxLayout(logContainer, BoxLayout.Y_AXIS));
        logContainer.setBackground(new Color(250, 250, 250));

        // Scroll pane
        scrollPane = new JScrollPane(logContainer);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(220, 220, 220), 1));
        scrollPane.getViewport().setBackground(new Color(250, 250, 250));
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        // Custom scrollbar
        JScrollBar verticalScrollBar = scrollPane.getVerticalScrollBar();
        verticalScrollBar.setUnitIncrement(16);
        verticalScrollBar.setPreferredSize(new Dimension(10, 0));

        add(scrollPane, BorderLayout.CENTER);

        // Auto-scroll timer
        autoScrollTimer = new Timer(100, e -> {
            JScrollBar vertical = scrollPane.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });
        autoScrollTimer.setRepeats(false);
    }

    public void addMessage(String message, MessageType type) {
        LogMessagePanel messagePanel = new LogMessagePanel(message, type);
        logContainer.add(messagePanel);
        logContainer.revalidate();
        logContainer.repaint();

        // Start auto-scroll
        autoScrollTimer.restart();
    }

    public void clearLog() {
        logContainer.removeAll();
        logContainer.revalidate();
        logContainer.repaint();
    }

    public enum MessageType {
        INFO, SUCCESS, DANGER, WARNING, SPECIAL, NORMAL
    }

    private class LogMessagePanel extends JPanel {
        public LogMessagePanel(String message, MessageType type) {
            setLayout(new BorderLayout());
            setBackground(new Color(250, 250, 250));
            setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

            // Timestamp
            String timestamp = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"));
            JLabel timeLabel = new JLabel(timestamp);
            timeLabel.setFont(new Font("Arial", Font.PLAIN, 10));
            timeLabel.setForeground(new Color(150, 150, 150));
            timeLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 2, 0));

            // Message content
            JTextArea messageArea = new JTextArea(message);
            messageArea.setEditable(false);
            messageArea.setLineWrap(true);
            messageArea.setWrapStyleWord(true);
            messageArea.setFont(new Font("Arial", Font.PLAIN, 12));
            messageArea.setForeground(messageColors[type.ordinal()]);
            messageArea.setBackground(new Color(250, 250, 250));
            messageArea.setBorder(null);
            messageArea.setOpaque(false);

            // Icon based on message type
            String emoji = "";
            switch (type) {
                case INFO: emoji = "💡"; break;
                case SUCCESS: emoji = "✅"; break;
                case DANGER: emoji = "💥"; break;
                case WARNING: emoji = "⚠"; break;
                case SPECIAL: emoji = "🎯"; break;
                case NORMAL: emoji = "📝"; break;
            }

            JLabel iconLabel = new JLabel(emoji);
            iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 16));
            iconLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 10));

            // Main content panel
            JPanel contentPanel = new JPanel(new BorderLayout(5, 0));
            contentPanel.setBackground(new Color(250, 250, 250));
            contentPanel.add(iconLabel, BorderLayout.WEST);
            contentPanel.add(messageArea, BorderLayout.CENTER);

            // Separator
            JSeparator separator = new JSeparator();
            separator.setForeground(new Color(240, 240, 240));

            JPanel mainPanel = new JPanel(new BorderLayout(3, 3));
            mainPanel.setBackground(new Color(250, 250, 250));
            mainPanel.add(timeLabel, BorderLayout.NORTH);
            mainPanel.add(contentPanel, BorderLayout.CENTER);
            mainPanel.add(separator, BorderLayout.SOUTH);

            add(mainPanel, BorderLayout.CENTER);
        }
    }
}