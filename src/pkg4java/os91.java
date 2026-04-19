/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package pkg4java;

/**
 *
 * @author laksh
 */
// no changes to imports
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;

import java.awt.Color;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import static javax.swing.WindowConstants.EXIT_ON_CLOSE;

public class os91 extends JFrame {
    private JTextField txtServerIP, txtBidAmount, txtUsername;
    private JTextArea txtOutput;
    private JButton btnConnect, btnSendBid;
    private Socket bidSocket;
    private PrintWriter out;
    private BufferedReader in;

    public os91() {
        setTitle("Buyer Client");
        setSize(450, 450);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(null);

        Color bgColor = new Color(255, 228, 225);
        Color fgColor = new Color(199, 21, 133);
        getContentPane().setBackground(bgColor);

        JLabel lblServerIP = new JLabel("Server IP:");
        lblServerIP.setBounds(20, 20, 100, 25);
        lblServerIP.setForeground(fgColor);
        add(lblServerIP);

        txtServerIP = new JTextField("172.16.6.52");
        txtServerIP.setBounds(120, 20, 200, 25);
        styleTextField(txtServerIP, bgColor, fgColor);
        add(txtServerIP);

        JLabel lblUsername = new JLabel("Username:");
        lblUsername.setBounds(20, 60, 100, 25);
        lblUsername.setForeground(fgColor);
        add(lblUsername);

        txtUsername = new JTextField();
        txtUsername.setBounds(120, 60, 200, 25);
        styleTextField(txtUsername, bgColor, fgColor);
        add(txtUsername);

        JLabel lblBid = new JLabel("Your Bid:");
        lblBid.setBounds(20, 100, 100, 25);
        lblBid.setForeground(fgColor);
        add(lblBid);

        txtBidAmount = new JTextField();
        txtBidAmount.setBounds(120, 100, 200, 25);
        styleTextField(txtBidAmount, bgColor, fgColor);
        add(txtBidAmount);

        btnConnect = new JButton("Connect to Auction");
        btnConnect.setBounds(120, 140, 200, 30);
        styleButton(btnConnect, fgColor);
        add(btnConnect);

        btnSendBid = new JButton("Send Bid");
        btnSendBid.setBounds(120, 180, 200, 30);
        styleButton(btnSendBid, fgColor);
        btnSendBid.setEnabled(false);
        add(btnSendBid);

        txtOutput = new JTextArea();
        txtOutput.setEditable(false);
        txtOutput.setBackground(bgColor);
        txtOutput.setForeground(fgColor);
        JScrollPane scrollPane = new JScrollPane(txtOutput);
        scrollPane.setBounds(20, 230, 390, 160);
        add(scrollPane);

        btnConnect.addActionListener(e -> connectToServer());
        btnSendBid.addActionListener(e -> sendBid());
    }

    private void connectToServer() {
        String serverIP = txtServerIP.getText();
        String username = txtUsername.getText().trim();

        if (username.isEmpty()) {
            JOptionPane.showMessageDialog(null, "Please enter a username.");
            return;
        }

        new Thread(() -> {
            try {
                bidSocket = new Socket(serverIP, 5000);
                in = new BufferedReader(new InputStreamReader(bidSocket.getInputStream()));
                out = new PrintWriter(bidSocket.getOutputStream(), true);

                out.println(username);

                String line;
                while ((line = in.readLine()) != null) {
                    txtOutput.append(line + "\n");
                }

            } catch (Exception ex) {
                ex.printStackTrace();
                txtOutput.append("Connection error: " + ex.getMessage() + "\n");
            }
        }).start();

        btnSendBid.setEnabled(true);
    }

    private void sendBid() {
        try {
            String bidText = txtBidAmount.getText();
            out.println(bidText);
            txtOutput.append("Sent bid: " + bidText + "\n");
        } catch (Exception ex) {
            ex.printStackTrace();
            txtOutput.append("Error sending bid.\n");
        }
    }

    private void styleTextField(JTextField field, Color bg, Color fg) {
        field.setBackground(bg);
        field.setForeground(fg);
        field.setCaretColor(fg);
    }

    private void styleButton(JButton button, Color bg) {
        button.setBackground(bg);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new os91().setVisible(true));
    }}
