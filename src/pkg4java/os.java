// package auctionos;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.concurrent.Semaphore;

public class os extends JFrame {

    private JPanel userButtonPanel;
    private JTextArea resultArea;
    private JButton startAuctionBtn;
    private Auction currentAuction;
    private int numberOfUsers;
    private JTextField itemNameField;
    private JTextField initialPriceField;

    public os() {
        numberOfUsers = getUserCountInput();
        initComponents();
    }

    // ----------- Auction Logic Classes -----------
    static class Item {
        String itemName;
        double basePrice;
        double highestBid;
        String highestBidder;
        boolean isSold = false;

        Item(String name, double price) {
            this.itemName = name;
            this.basePrice = price;
            this.highestBid = price;
            this.highestBidder = "None";
        }
    }

    static class Auction implements Runnable {
        Item item;
        int durationSeconds;
        JTextArea output;
        Semaphore semaphore = new Semaphore(3);

        public Auction(Item item, int durationSeconds, JTextArea output) {
            this.item = item;
            this.durationSeconds = durationSeconds;
            this.output = output;
        }

        public void placeBid(String bidderName, double amount) {
            new Thread(() -> {
                try {
                    semaphore.acquire();
                    synchronized (this) {
                        if (!item.isSold && amount > item.highestBid) {
                            item.highestBid = amount;
                            item.highestBidder = bidderName;
                            output.append("✅ " + bidderName + " bid $" + amount + "\n");
                        } else {
                            output.append("❌ " + bidderName + "'s bid of $" + amount + " was rejected.\n");
                        }
                    }
                } catch (InterruptedException e) {
                    output.append("⚠ Error while bidding.\n");
                } finally {
                    semaphore.release();
                }
            }).start();
        }

        @Override
        public void run() {
            output.append("🎯 Auction started for: " + item.itemName + " | Base: $" + item.basePrice + "\n");
            try {
                Thread.sleep(durationSeconds * 1000);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }

            item.isSold = true;
            output.append("🏁 Auction ended!\nWinner: " + item.highestBidder + " | Price: $" + item.highestBid + "\n\n");

            try (FileWriter writer = new FileWriter("auction_log.txt", true)) {
                writer.write("Item: " + item.itemName + ", Winner: " + item.highestBidder + ", Price: $" + item.highestBid + ", Time: " + LocalDateTime.now() + "\n");
            } catch (IOException e) {
                output.append("⚠ Could not log to file.\n");
            }
        }
    }

    // ----------- Setup GUI -----------
    private void initComponents() {
        setTitle("Auction System (Dynamic Users)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setLocationRelativeTo(null);

        Color backgroundColor = new Color(255, 228, 225); // Light baby pink
        Color textAreaColor = new Color(255, 240, 245);   // Slightly lighter pink for textarea

        startAuctionBtn = new JButton("Start Auction");

        itemNameField = new JTextField();
        itemNameField.setFont(new Font("SansSerif", Font.PLAIN, 20));
        itemNameField.setPreferredSize(new Dimension(300, 50));
        itemNameField.setBorder(BorderFactory.createTitledBorder("Enter Item Name"));
        itemNameField.setBackground(backgroundColor);

        initialPriceField = new JTextField();
        initialPriceField.setFont(new Font("SansSerif", Font.PLAIN, 20));
        initialPriceField.setPreferredSize(new Dimension(300, 50));
        initialPriceField.setBorder(BorderFactory.createTitledBorder("Enter Initial Price"));
        initialPriceField.setBackground(backgroundColor);

        resultArea = new JTextArea();
        resultArea.setFont(new Font("Monospaced", Font.PLAIN, 16));
        resultArea.setRows(18);
        resultArea.setColumns(50);
        resultArea.setLineWrap(true);
        resultArea.setWrapStyleWord(true);
        resultArea.setEditable(false);
        resultArea.setBackground(textAreaColor);

        JScrollPane scrollPane = new JScrollPane(resultArea);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        scrollPane.getViewport().setBackground(textAreaColor);

        userButtonPanel = new JPanel(new GridLayout(0, 5, 10, 10));
        userButtonPanel.setBackground(backgroundColor);

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 15));
        topPanel.setBackground(backgroundColor);
        topPanel.add(startAuctionBtn);
        topPanel.add(itemNameField);
        topPanel.add(initialPriceField);

        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBorder(BorderFactory.createTitledBorder("Bidding Users"));
        centerPanel.setBackground(backgroundColor);
        centerPanel.add(userButtonPanel, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBorder(BorderFactory.createTitledBorder("Auction Updates"));
        bottomPanel.setBackground(backgroundColor);
        bottomPanel.add(scrollPane, BorderLayout.CENTER);

        getContentPane().setBackground(backgroundColor); // JFrame background
        setLayout(new BorderLayout(10, 10));
        add(topPanel, BorderLayout.NORTH);
        add(centerPanel, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        // ----------- Button Logic -----------
        startAuctionBtn.addActionListener(e -> startAuction());

        for (int i = 1; i <= numberOfUsers; i++) {
            String userName = "User " + i;
            JButton userBtn = new JButton(userName);
            userBtn.setPreferredSize(new Dimension(150, 40));
            userBtn.setFont(new Font("Arial", Font.BOLD, 14));

            userBtn.addActionListener(e -> {
                if (currentAuction == null || currentAuction.item.isSold) {
                    resultArea.append("❗ Auction is not running or has ended.\n");
                    return;
                }

                String input = JOptionPane.showInputDialog(this, "Enter bid amount for " + userName + ":");
                if (input != null && !input.trim().isEmpty()) {
                    try {
                        double bid = Double.parseDouble(input.trim());
                        currentAuction.placeBid(userName, bid);
                    } catch (NumberFormatException ex) {
                        resultArea.append("⚠ Invalid bid amount.\n");
                    }
                }
            });

            userButtonPanel.add(userBtn);
        }

        setVisible(true);
    }

    // ----------- Start Auction Logic -----------
    private void startAuction() {
        String itemName = itemNameField.getText().trim();
        String initialPriceStr = initialPriceField.getText().trim();

        if (itemName.isEmpty() || initialPriceStr.isEmpty()) {
            resultArea.append("⚠ Please enter item name and initial price.\n");
            return;
        }

        try {
            double initialPrice = Double.parseDouble(initialPriceStr);
            Item item = new Item(itemName, initialPrice);
            currentAuction = new Auction(item, 30, resultArea);
            Thread auctionThread = new Thread(currentAuction);
            auctionThread.start();
            startAuctionBtn.setEnabled(false);
        } catch (NumberFormatException e) {
            resultArea.append("⚠ Invalid price.\n");
        }
    }

    // ----------- Get user count input -----------
    private int getUserCountInput() {
        while (true) {
            String input = JOptionPane.showInputDialog(null, "Enter number of users (1–10):", "User Setup", JOptionPane.QUESTION_MESSAGE);
            if (input == null) System.exit(0);
            try {
                int count = Integer.parseInt(input.trim());
                if (count >= 1 && count <= 10) return count;
                else JOptionPane.showMessageDialog(null, "Please enter a number between 1 and 10.");
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(null, "Invalid number.");
            }
        }
    }

    // ----------- Main method -----------
    public static void main(String[] args) {
        SwingUtilities.invokeLater(os::new);
    }
}
