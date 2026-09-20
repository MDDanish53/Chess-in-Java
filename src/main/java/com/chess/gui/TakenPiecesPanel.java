package com.chess.gui;

import com.chess.engine.board.Move;
import com.chess.engine.pieces.Piece;
import com.google.common.primitives.Ints;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import static com.chess.gui.Table.*;

import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

public class TakenPiecesPanel extends JPanel {

    private final JPanel northPanel;
    private final JPanel southPanel;

    private static final Color PANEL_BG =
            new Color(24, 27, 32);

    private static final Color SECTION_BG =
            new Color(30, 34, 40);

    private static final Color BORDER_COLOR =
            new Color(65, 70, 78);

    public TakenPiecesPanel() {

        super(new BorderLayout());

        setBackground(PANEL_BG);

        setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                BORDER_COLOR,
                                1
                        ),
                        new EmptyBorder(
                                8, 6, 8, 6
                        )
                )
        );

        northPanel =
                new JPanel(
                        new GridLayout(0, 4, 4, 4)
                );

        southPanel =
                new JPanel(
                        new GridLayout(0, 4, 4, 4)
                );

        northPanel.setBackground(SECTION_BG);
        southPanel.setBackground(SECTION_BG);

        northPanel.setBorder(
                new EmptyBorder(5, 4, 5, 4)
        );

        southPanel.setBorder(
                new EmptyBorder(5, 4, 5, 4)
        );
        northPanel.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                resizeAllPieces(northPanel);
            }
        });

        southPanel.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                resizeAllPieces(southPanel);
            }
        });

        add(northPanel, BorderLayout.NORTH);
        add(southPanel, BorderLayout.SOUTH);
    }

    public void redo(final MoveLog moveLog) {

        southPanel.removeAll();
        northPanel.removeAll();

        final List<Piece> whiteTakenPieces =
                new ArrayList<>();

        final List<Piece> blackTakenPieces =
                new ArrayList<>();

        for (final Move move : moveLog.getMoves()) {

            if (move.isAttack()) {

                final Piece takenPiece =
                        move.getAttackedPiece();

                if (takenPiece.getPieceAlliance().isWhite()) {

                    whiteTakenPieces.add(takenPiece);

                } else if (
                        takenPiece.getPieceAlliance().isBlack()) {

                    blackTakenPieces.add(takenPiece);
                }
            }
        }

        Comparator<Piece> comparator =
                new Comparator<Piece>() {
                    @Override
                    public int compare(
                            Piece o1,
                            Piece o2) {

                        return Ints.compare(
                                o1.getPieceValue(),
                                o2.getPieceValue()
                        );
                    }
                };

        Collections.sort(
                whiteTakenPieces,
                comparator
        );

        Collections.sort(
                blackTakenPieces,
                comparator
        );

        // Black pieces captured
        // shown on White side
        for (final Piece piece : blackTakenPieces) {

            addPiece(
                    southPanel,
                    piece
            );
        }

        // White pieces captured
        // shown on Black side
        for (final Piece piece : whiteTakenPieces) {

            addPiece(
                    northPanel,
                    piece
            );
        }

        revalidate();
        repaint();
    }

    private void addPiece(JPanel panel, Piece takenPiece) {
        try {
            String path =
                    "art/simple/" +
                            takenPiece.getPieceAlliance().toString().substring(0, 1) +
                            takenPiece.toString() +
                            ".png";

            BufferedImage image =
                    ImageIO.read(new File(path));

            JLabel imageLabel = new JLabel();

            imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
            imageLabel.setVerticalAlignment(SwingConstants.CENTER);

            // Original image save kar do
            imageLabel.putClientProperty("originalImage", image);

            panel.add(imageLabel);

            // Panel resize hone par piece bhi resize hoga
            resizePiece(imageLabel, panel);

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void resizePiece(JLabel label, JPanel panel) {

        BufferedImage image =
                (BufferedImage) label.getClientProperty("originalImage");

        if (image == null) {
            return;
        }

        int panelWidth = panel.getWidth();

        // 4 pieces per row
        int pieceSize = (panelWidth - 20) / 4;

        // Reasonable limits
        pieceSize = Math.max(35, Math.min(pieceSize, 90));

        Image scaledImage =
                image.getScaledInstance(
                        pieceSize,
                        pieceSize,
                        Image.SCALE_SMOOTH
                );

        label.setIcon(new ImageIcon(scaledImage));
    }

    private void resizeAllPieces(JPanel panel) {

        for (Component component : panel.getComponents()) {

            if (component instanceof JLabel label) {
                resizePiece(label, panel);
            }
        }

        panel.revalidate();
        panel.repaint();
    }
}