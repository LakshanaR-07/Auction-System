/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package pkg4java;

/**
 *
 * @author laksh
 */
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.*;

public class os92 extends JFrame {

    public os92() {
        setTitle("Online Auction System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 700);
        setLocationRelativeTo(null); // Center on screen

        // Background panel with image
        setContentPane(new JLabel(new ImageIcon("C:\\\\Users\\\\laksh\\\\OneDrive\\\\Pictures\\\\Screenshots\\\\Screenshot 2025-05-01 132555.png")));
        setLayout(null); // Using absolute layout

        // Button 1: Start Bidding
        JButton sbutton = new JButton("Server");
        sbutton.setBounds(200, 580, 200, 40);
        sbutton.setBackground(new Color(255, 182, 193)); // Light pink
        sbutton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                // Open SecondPage when button is clicked
                new os9().setVisible(true);
                dispose(); // Optional: close current window
            }
        });
        add(sbutton);
        

        // Button 2: View Items
        JButton cbutton = new JButton("Client");
        cbutton.setBounds(480, 580, 200, 40);
        cbutton.setBackground(new Color(255, 182, 193)); // Light pink
        cbutton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                // Open SecondPage when button is clicked
                new os91().setVisible(true);
                dispose(); // Optional: close current window
            }
        });
        add(cbutton);

        setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new os92());
    }
}

