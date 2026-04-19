/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package pkg4java;
/**
 *
 * @author laksh
 */
import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.List;

public class os11 extends JFrame {
    private JTextField txtType, txtItem, txtMinPrice, txtBidCount, txtTimer;
    private JTextArea txtLog;
    private JButton btnStartAuction;
    private Timer auctionTimer;
    private volatile boolean auctionActive = false;
    private List<PrintWriter> clientWriters = Collections.synchronizedList(new ArrayList<>());
    private BufferedWriter logWriter;

    public os11() {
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

        btnStartAuction.addActionListener(e -> {
            String type = txtType.getText();
            String item = txtItem.getText();
            double minPrice = Double.parseDouble(txtMinPrice.getText());
            int bidderCount = Integer.parseInt(txtBidCount.getText());
            int duration = 30;

            txtLog.append("Auction started for item: " + item + "\n");
            auctionActive = true;
            startCountdown(duration);

            new Thread(() -> {
                try {
                    startAuctionServer(type, item, minPrice, bidderCount);
                } catch (Exception ex) {
                    ex.printStackTrace();
                    appendLog("Error: " + ex.getMessage());
                }
            }).start();
        });

        // Open the file for logging as soon as the server starts
        try {
            File logFile = new File("auction_log.txt");
            if (!logFile.exists()) {
                logFile.createNewFile();  // Create the file if it doesn't exist
            }
            logWriter = new BufferedWriter(new FileWriter(logFile));  // Open the file in append mode
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void styleTextField(JTextField field, Color bg, Color fg) {
        field.setBackground(bg);
        field.setForeground(fg);
        field.setCaretColor(fg);
    }

    private void appendLog(String message) {
        SwingUtilities.invokeLater(() -> {
            txtLog.append(message + "\n");
            try {
                // Write the log to the file directly after appending to the JTextArea
                if (logWriter != null) {
                    logWriter.write(message + "\n");
                    logWriter.flush();  // Make sure the data is written to the file immediately
                }
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        });
    }

    public void startCountdown(int seconds) {
        if (auctionTimer != null && auctionTimer.isRunning()) {
            auctionTimer.stop();
        }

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
                    appendLog("Time's up! Auction duration ended.");
                }
            }
        });
        auctionTimer.start();
    }

    public void startAuctionServer(String type, String item, double minPrice, int bidderCount) throws IOException {
        ServerSocket serverSocket = new ServerSocket(5000);
        Map<String, Double> highestBids = Collections.synchronizedMap(new HashMap<>());
        Map<Socket, String> connectedClients = Collections.synchronizedMap(new HashMap<>());

        appendLog("Waiting for " + bidderCount + " buyers to connect...");

        while (connectedClients.size() < bidderCount) {
            Socket clientSocket = serverSocket.accept();
            BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true);
            String username = in.readLine();
            connectedClients.put(clientSocket, username);
            clientWriters.add(out);

            appendLog("Buyer connected: " + username);

            out.println("Auction for: " + item + " | Minimum Price: " + minPrice);
            out.println("Enter your bid:");

            new Thread(() -> {
                try {
                    while (auctionActive) {
                        String input = in.readLine();
                        if (input == null || input.equalsIgnoreCase("exit")) {
                            appendLog("Buyer " + username + " exited.");
                            break;
                        }

                        try {
                            double bid = Double.parseDouble(input);
                            if (bid >= minPrice) {
                                synchronized (highestBids) {
                                    double current = highestBids.getOrDefault(username, 0.0);
                                    if (bid > current) {
                                        highestBids.put(username, bid);
                                        String bidMsg = "New bid by " + username + ": " + bid;
                                        appendLog(bidMsg);
                                        broadcastToClients(bidMsg);
                                    } else {
                                        out.println("Bid not higher than your previous bid. Try again.");
                                    }
                                }
                            } else {
                                out.println("Bid too low. Must be at least " + minPrice);
                            }
                        } catch (NumberFormatException ex) {
                            out.println("Invalid input. Enter a number.");
                        }
                    }

                    in.close();
                    out.close();
                    clientSocket.close();

                } catch (IOException ex) {
                    appendLog("Error with client: " + ex.getMessage());
                }
            }).start();
        }

        while (auctionActive) {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException ignored) {}
        }

        serverSocket.close();

        String winnerUsername = null;
        double maxBid = minPrice;

        for (Map.Entry<String, Double> entry : highestBids.entrySet()) {
            if (entry.getValue() > maxBid) {
                maxBid = entry.getValue();
                winnerUsername = entry.getKey();
            }
        }

        if (winnerUsername != null) {
            String winnerMessage = "Auction ended. Winner: " + winnerUsername + " with bid: " + maxBid;
            appendLog(winnerMessage);
            broadcastToClients(winnerMessage);
            JOptionPane.showMessageDialog(this, winnerMessage, "Auction Result", JOptionPane.INFORMATION_MESSAGE);
        } else {
            String noWinnerMessage = "No valid bids above minimum price.";
            appendLog(noWinnerMessage);
            broadcastToClients(noWinnerMessage);
            JOptionPane.showMessageDialog(this, noWinnerMessage, "Auction Result", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void broadcastToClients(String message) {
        for (PrintWriter out : clientWriters) {
            out.println(message);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new os11().setVisible(true));
    }
}
