package pkg4java;

import javax.swing.*;
import java.awt.*;
import javax.swing.Timer;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;
public class os9 extends JFrame {
    private JTextField txtType, txtItem, txtMinPrice, txtBidCount, txtTimer;
    private JTextArea txtLog;
    private JButton btnStartAuction;
    public Timer auctionTimer;
    private volatile boolean auctionActive = false;
    private final List<PrintWriter> clientWriters = new CopyOnWriteArrayList<>();
    private final Object lock = new Object();
    private BufferedWriter logWriter;

    public os9() {
        setTitle("Auction Server (Seller)");
        setSize(520, 450);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(null);
        Color bgColor = new Color(255, 228, 225);
        Color fgColor = new Color(199, 21, 133);
        getContentPane().setBackground(bgColor);

        JLabel lblType = new JLabel("Auction Type:");
        lblType.setBounds(20, 20, 100, 25);
        lblType.setForeground(fgColor);
        add(lblType);

        txtType = new JTextField();
        txtType.setBounds(130, 20, 150, 25);
        styleTextField(txtType, bgColor, fgColor);
        add(txtType);

        JLabel lblItem = new JLabel("Item Name:");
        lblItem.setBounds(20, 60, 100, 25);
        lblItem.setForeground(fgColor);
        add(lblItem);

        txtItem = new JTextField();
        txtItem.setBounds(130, 60, 150, 25);
        styleTextField(txtItem, bgColor, fgColor);
        add(txtItem);

        JLabel lblMinPrice = new JLabel("Minimum Price:");
        lblMinPrice.setBounds(20, 100, 100, 25);
        lblMinPrice.setForeground(fgColor);
        add(lblMinPrice);

        txtMinPrice = new JTextField();
        txtMinPrice.setBounds(130, 100, 150, 25);
        styleTextField(txtMinPrice, bgColor, fgColor);
        add(txtMinPrice);

        JLabel lblBidCount = new JLabel("Number of Bidders:");
        lblBidCount.setBounds(20, 140, 150, 25);
        lblBidCount.setForeground(fgColor);
        add(lblBidCount);

        txtBidCount = new JTextField();
        txtBidCount.setBounds(170, 140, 110, 25);
        styleTextField(txtBidCount, bgColor, fgColor);
        add(txtBidCount);

        JLabel lblTimer = new JLabel("Timer (seconds):");
        lblTimer.setBounds(20, 180, 100, 25);
        lblTimer.setForeground(fgColor);
        add(lblTimer);

        txtTimer = new JTextField();
        txtTimer.setBounds(130, 180, 150, 25);
        txtTimer.setEditable(false);
        styleTextField(txtTimer, bgColor, fgColor);
        add(txtTimer);

        btnStartAuction = new JButton("Start Auction");
        btnStartAuction.setBounds(300, 100, 150, 30);
        btnStartAuction.setBackground(fgColor);
        btnStartAuction.setForeground(Color.WHITE);
        add(btnStartAuction);

        txtLog = new JTextArea();
        txtLog.setEditable(false);
        txtLog.setBackground(bgColor);
        txtLog.setForeground(fgColor);
        JScrollPane scrollPane = new JScrollPane(txtLog);
        scrollPane.setBounds(20, 220, 460, 170);
        add(scrollPane);

        btnStartAuction.addActionListener(e -> startAuction());

        try {
            File logFile = new File("auction_log.txt");
            if (!logFile.exists()) logFile.createNewFile();
            logWriter = new BufferedWriter(new FileWriter(logFile, true));
        } catch (IOException e) {
            showError("Logging failed: " + e.getMessage());
        }
    }

    private void startAuction() {
        String type = txtType.getText();
        String item = txtItem.getText();
        double minPrice = Double.parseDouble(txtMinPrice.getText());
        int bidderCount = Integer.parseInt(txtBidCount.getText());
        int duration = 30;

        appendLog("Auction started for item: " + item);
        auctionActive = true;
        startCountdown(duration);

        new Thread(() -> {
            try {
                startAuctionServer(type, item, minPrice, bidderCount);
            } catch (Exception ex) {
                appendLog("Error: " + ex.getMessage());
                showError("Server error: " + ex.getMessage());
            }
        }).start();
    }

    private void startCountdown(int seconds) {
        if (auctionTimer != null && auctionTimer.isRunning()) auctionTimer.stop();

        auctionTimer = new Timer(1000, new ActionListener() {
            int timeLeft = seconds;

            public void actionPerformed(ActionEvent e) {
                if (timeLeft >= 0) {
                    txtTimer.setText(timeLeft + "s");
                    timeLeft--;
                } else {
                    auctionTimer.stop();
                    auctionActive = false;
                    txtTimer.setText("Auction Ended");
                    appendLog("Time's up! Auction ended.");
                }
            }
        });
        auctionTimer.start();
    }

    private void startAuctionServer(String type, String item, double minPrice, int bidderCount) throws IOException {
        ServerSocket serverSocket = new ServerSocket(5000);
        Map<String, Double> highestBids = Collections.synchronizedMap(new HashMap<>());
        Map<Socket, String> connectedClients = Collections.synchronizedMap(new HashMap<>());

        appendLog("Waiting for " + bidderCount + " buyers to connect...");

        try {
            while (connectedClients.size() < bidderCount) {
                Socket clientSocket = serverSocket.accept();
                BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true);

                String username = in.readLine();
                synchronized (lock) {
                    connectedClients.put(clientSocket, username);
                    clientWriters.add(out);
                }
                appendLog("Buyer connected: " + username);

                out.println("Auction for: " + item + " | Minimum Price: " + minPrice);
                out.println("Enter your bid:");

                new Thread(() -> handleClient(in, out, clientSocket, username, minPrice, highestBids)).start();
            }

            while (auctionActive) {
                Thread.sleep(1000);
            }

        } catch (InterruptedException e) {
            appendLog("Server interrupted: " + e.getMessage());
        } finally {
            closeAllConnections(connectedClients);
            serverSocket.close();
        }

        determineWinner(highestBids, minPrice);
    }

    private void handleClient(BufferedReader in, PrintWriter out, Socket clientSocket, String username, double minPrice, Map<String, Double> highestBids) {
        try {
            String input;
            while (auctionActive && (input = in.readLine()) != null) {
                if (input.equalsIgnoreCase("exit")) {
                    appendLog("Buyer " + username + " exited.");
                    break;
                }

                try {
                    double bid = Double.parseDouble(input);
                    if (bid >= minPrice) {
                        synchronized (lock) {
                            double current = highestBids.getOrDefault(username, 0.0);
                            if (bid > current) {
                                highestBids.put(username, bid);
                                String bidMsg = "New bid by " + username + ": " + bid;
                                appendLog(bidMsg);
                                broadcastToClients(bidMsg);
                            } else {
                                out.println("Bid not higher than your previous bid.");
                            }
                        }
                    } else {
                        out.println("Bid too low. Minimum: " + minPrice);
                    }
                } catch (NumberFormatException ex) {
                    out.println("Invalid input. Please enter a number.");
                }
            }
        } catch (IOException e) {
            appendLog("Client error: " + e.getMessage());
        } finally {
            try {
                in.close();
                out.close();
                clientSocket.close();
            } catch (IOException ignored) {}
        }
    }

    private void closeAllConnections(Map<Socket, String> connectedClients) {
        for (Socket socket : connectedClients.keySet()) {
            try {
                socket.close();
            } catch (IOException ignored) {}
        }
    }

    private void determineWinner(Map<String, Double> highestBids, double minPrice) {
        String winnerUsername = null;
        double maxBid = minPrice;

        synchronized (lock) {
            for (Map.Entry<String, Double> entry : highestBids.entrySet()) {
                if (entry.getValue() > maxBid) {
                    maxBid = entry.getValue();
                    winnerUsername = entry.getKey();
                }
            }
        }

        if (winnerUsername != null) {
            String winnerMessage = "Auction ended. Winner: " + winnerUsername + " with bid: " + maxBid;
            appendLog(winnerMessage);
            broadcastToClients(winnerMessage);
            JOptionPane.showMessageDialog(this, winnerMessage, "Auction Result", JOptionPane.INFORMATION_MESSAGE);
        } else {
            String noWinner = "No valid bids above minimum price.";
            appendLog(noWinner);
            broadcastToClients(noWinner);
            JOptionPane.showMessageDialog(this, noWinner, "Auction Result", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void broadcastToClients(String message) {
        for (PrintWriter out : clientWriters) {
            out.println(message);
        }
    }

    private void appendLog(String message) {
        SwingUtilities.invokeLater(() -> {
            synchronized (lock) {
                txtLog.append(message + "\n");
                try {
                    if (logWriter != null) {
                        logWriter.write(message + "\n");
                        logWriter.flush();
                    }
                } catch (IOException e) {
                    showError("Logging error: " + e.getMessage());
                }
            }
        });
    }

    private void showError(String error) {
        JOptionPane.showMessageDialog(this, error, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private void styleTextField(JTextField field, Color bg, Color fg) {
        field.setBackground(bg);
        field.setForeground(fg);
        field.setCaretColor(fg);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new os9().setVisible(true));
    }
}